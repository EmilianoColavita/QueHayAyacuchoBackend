package com.quehay.noticia;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.DatosInvalidosException;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.PaginaResponse;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.common.Slugs;
import com.quehay.media.MediaProperties;
import com.quehay.noticia.dto.CambioEstadoNoticia;
import com.quehay.noticia.dto.NoticiaAdmin;
import com.quehay.noticia.dto.NoticiaAdminRequest;

import lombok.RequiredArgsConstructor;

/** Noticias desde el panel de admin: todas, en cualquier estado, incluidas las programadas a futuro. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticiaAdminService {

	/** Estado con que nace una noticia si el admin no pide otro (igual que los eventos del admin). */
	static final EstadoPublicacion ESTADO_INICIAL = EstadoPublicacion.PUBLICADO;

	/** Las últimas cargadas primero. */
	static final Sort ORDEN_ADMIN = Sort.by(Sort.Order.desc("id"));

	private final NoticiaRepository noticias;
	private final MediaProperties media;
	private final Clock clock;

	public PaginaResponse<NoticiaAdmin> listar(EstadoPublicacion estado, int page, int size) {
		var pageable = PageRequest.of(page, size, ORDEN_ADMIN);
		var pagina = estado == null ? noticias.findAll(pageable) : noticias.findByEstado(estado, pageable);
		OffsetDateTime ahora = OffsetDateTime.now(clock);
		return PaginaResponse.de(pagina, n -> NoticiaAdmin.de(n, ahora));
	}

	public NoticiaAdmin obtener(Long id) {
		return NoticiaAdmin.de(buscar(id), OffsetDateTime.now(clock));
	}

	@Transactional
	public NoticiaAdmin crear(NoticiaAdminRequest datos) {
		String titulo = titulo(datos.titulo());
		Noticia noticia = new Noticia(titulo, Slugs.slugUnico(titulo, noticias::existsBySlug));
		noticia.setEstado(datos.estado() != null ? datos.estado() : ESTADO_INICIAL);
		aplicar(noticia, datos);
		return guardar(noticia);
	}

	/** Reemplaza los datos editables. El slug no cambia; estado null = no cambia. */
	@Transactional
	public NoticiaAdmin actualizar(Long id, NoticiaAdminRequest datos) {
		Noticia noticia = buscar(id);
		noticia.setTitulo(titulo(datos.titulo()));
		if (datos.estado() != null) {
			noticia.setEstado(datos.estado());
		}
		aplicar(noticia, datos);
		return guardar(noticia);
	}

	@Transactional
	public NoticiaAdmin cambiarEstado(Long id, CambioEstadoNoticia cambio) {
		Noticia noticia = buscar(id);
		noticia.setEstado(cambio.estado());
		return guardar(noticia);
	}

	@Transactional
	public void borrar(Long id) {
		noticias.delete(buscar(id));
	}

	private void aplicar(Noticia noticia, NoticiaAdminRequest datos) {
		String imagenUrl = textoONulo(datos.imagenUrl());
		if (imagenUrl != null && !media.esUrlPropia(imagenUrl)) {
			throw new DatosInvalidosException("imagenUrl", "La imagen tiene que subirse con POST /admin/media");
		}
		noticia.setResumen(textoONulo(datos.resumen()));
		noticia.setContenido(textoONulo(datos.contenido()));
		noticia.setImagenUrl(imagenUrl);
		if (datos.publicadaEn() != null) {
			noticia.setPublicadaEn(datos.publicadaEn());
		}
	}

	/**
	 * Una noticia PUBLICADA sin fecha no aparecería nunca en la API pública (filtra {@code publicadaEn <= ahora}):
	 * en ese caso se publica ahora.
	 */
	private NoticiaAdmin guardar(Noticia noticia) {
		OffsetDateTime ahora = OffsetDateTime.now(clock);
		if (noticia.getEstado() == EstadoPublicacion.PUBLICADO && noticia.getPublicadaEn() == null) {
			noticia.setPublicadaEn(ahora);
		}
		return NoticiaAdmin.de(noticias.saveAndFlush(noticia), ahora);
	}

	private Noticia buscar(Long id) {
		return noticias.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe la noticia " + id));
	}

	private static String titulo(String titulo) {
		String limpio = titulo.strip();
		try {
			Slugs.slugify(limpio);
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException("titulo", "El título tiene que tener letras o números");
		}
		return limpio;
	}

	private static String textoONulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}
}
