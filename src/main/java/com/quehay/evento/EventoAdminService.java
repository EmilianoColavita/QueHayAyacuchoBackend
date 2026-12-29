package com.quehay.evento;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.categoria.Categoria;
import com.quehay.categoria.CategoriaRepository;
import com.quehay.common.DatosInvalidosException;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Instagram;
import com.quehay.common.PaginaResponse;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.common.Slugs;
import com.quehay.evento.dto.CambioDestacado;
import com.quehay.evento.dto.CambioEstado;
import com.quehay.evento.dto.EventoAdmin;
import com.quehay.evento.dto.EventoAdminRequest;
import com.quehay.evento.dto.OrganizadorDatos;
import com.quehay.lugar.Lugar;
import com.quehay.lugar.LugarRepository;
import com.quehay.media.MediaProperties;
import com.quehay.organizador.Organizador;
import com.quehay.organizador.OrganizadorService;

import lombok.RequiredArgsConstructor;

/**
 * Eventos desde el panel de admin: alta, edición, baja, destacado y moderación (cola de PENDIENTES,
 * aprobar = PUBLICADO, rechazar = RECHAZADO). Ve los eventos en cualquier estado, incluidos los pasados.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventoAdminService {

	/**
	 * Estado con que nace un evento cargado por el admin si no pide otro (P-005, confirmado por el dueño:
	 * nace PUBLICADO; puede elegir PENDIENTE).
	 */
	static final EstadoPublicacion ESTADO_INICIAL_ADMIN = EstadoPublicacion.PUBLICADO;

	/** Cola de moderación: lo que llegó primero se revisa primero. */
	static final Sort ORDEN_COLA = Sort.by(Sort.Order.asc("creadoEn"), Sort.Order.asc("id"));
	/** Resto de los listados: los más futuros primero. */
	static final Sort ORDEN_ADMIN = Sort.by(Sort.Order.desc("fechaInicio"), Sort.Order.desc("id"));

	private final EventoRepository eventos;
	private final CategoriaRepository categorias;
	private final LugarRepository lugares;
	private final OrganizadorService organizadorService;
	private final MediaProperties media;
	private final CupoDestacados cupoDestacados;
	private final Clock clock;

	public PaginaResponse<EventoAdmin> listar(EstadoPublicacion estado, int page, int size) {
		OffsetDateTime ahora = OffsetDateTime.now(clock);
		Page<Evento> pagina;
		if (estado == null) {
			pagina = eventos.findTodos(PageRequest.of(page, size, ORDEN_ADMIN));
		} else {
			Pageable pageable = PageRequest.of(page, size,
					estado == EstadoPublicacion.PENDIENTE ? ORDEN_COLA : ORDEN_ADMIN);
			pagina = eventos.findByEstado(estado, pageable);
		}
		return PaginaResponse.de(pagina, e -> EventoMapper.aAdmin(e, ahora));
	}

	public EventoAdmin obtener(Long id) {
		return EventoMapper.aAdmin(buscar(id), OffsetDateTime.now(clock));
	}

	@Transactional
	public EventoAdmin crear(EventoAdminRequest datos) {
		Categoria categoria = categoria(datos.categoria());
		exigirTituloConSlug(datos.titulo());
		Evento evento = new Evento(datos.titulo().strip(), Slugs.slugUnico(datos.titulo(), eventos::existsBySlug),
				datos.fechaInicio(), categoria, OrigenEvento.ADMIN);
		evento.setEstado(datos.estado() != null ? datos.estado() : ESTADO_INICIAL_ADMIN);
		aplicar(evento, datos, categoria);
		return EventoMapper.aAdmin(eventos.saveAndFlush(evento), OffsetDateTime.now(clock));
	}

	/** Reemplaza los datos editables. El slug, el origen y el destacado no cambian; estado null = no cambia. */
	@Transactional
	public EventoAdmin actualizar(Long id, EventoAdminRequest datos) {
		Evento evento = buscar(id);
		Categoria categoria = categoria(datos.categoria());
		exigirTituloConSlug(datos.titulo());
		evento.setTitulo(datos.titulo().strip());
		if (datos.estado() != null) {
			evento.setEstado(datos.estado());
		}
		aplicar(evento, datos, categoria);
		return EventoMapper.aAdmin(eventos.saveAndFlush(evento), OffsetDateTime.now(clock));
	}

	/** Moderación: aprobar (PUBLICADO), rechazar (RECHAZADO) o volver a la cola (PENDIENTE). */
	@Transactional
	public EventoAdmin cambiarEstado(Long id, CambioEstado cambio) {
		Evento evento = buscar(id);
		evento.setEstado(cambio.estado());
		return EventoMapper.aAdmin(eventos.saveAndFlush(evento), OffsetDateTime.now(clock));
	}

	/** Marca o desmarca el destacado. Al marcar se respeta el cupo de destacados por día (409 si está lleno). */
	@Transactional
	public EventoAdmin cambiarDestacado(Long id, CambioDestacado cambio) {
		Evento evento = buscar(id);
		OffsetDateTime ahora = OffsetDateTime.now(clock);
		boolean destacado = cambio.destacado();
		if (destacado && cambio.destacadoHasta() != null && !cambio.destacadoHasta().isAfter(ahora)) {
			throw new DatosInvalidosException("destacadoHasta", "La fecha de fin del destacado tiene que ser futura");
		}
		if (destacado) {
			cupoDestacados.verificar(evento, ahora);
		}
		evento.setDestacado(destacado);
		evento.setDestacadoHasta(destacado ? cambio.destacadoHasta() : null);
		return EventoMapper.aAdmin(eventos.saveAndFlush(evento), ahora);
	}

	@Transactional
	public void borrar(Long id) {
		eventos.delete(buscar(id));
	}

	private void aplicar(Evento evento, EventoAdminRequest datos, Categoria categoria) {
		RangoFechas rango = RangoFechas.de(datos.fechaInicio(), datos.fechaFin(), datos.esHoraAConfirmar());
		evento.setCategoria(categoria);
		evento.setFechaInicio(rango.inicio());
		evento.setFechaFin(rango.fin());
		evento.setHoraAConfirmar(datos.esHoraAConfirmar());
		evento.setDescripcion(textoONulo(datos.descripcion()));
		evento.setGratis(datos.esGratis());
		evento.setPrecio(datos.esGratis() ? null : datos.precio());
		evento.setLinkEntradas(textoONulo(datos.linkEntradas()));
		evento.setImagenUrl(imagenUrl(datos.imagenUrl()));
		String contactoEmail = textoONulo(datos.contactoEmail());
		evento.setContactoEmail(contactoEmail);
		evento.setLugar(lugar(datos.lugarId()));
		evento.setOrganizador(organizador(datos.organizador(), contactoEmail));
	}

	private Evento buscar(Long id) {
		return eventos.findConRelacionesById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe el evento " + id));
	}

	private Categoria categoria(String slug) {
		String limpio = slug.strip();
		return categorias.findBySlug(limpio)
				.orElseThrow(() -> new DatosInvalidosException("categoria", "La categoría '%s' no existe".formatted(limpio)));
	}

	private Lugar lugar(Long lugarId) {
		if (lugarId == null) {
			return null;
		}
		return lugares.findById(lugarId)
				.orElseThrow(() -> new DatosInvalidosException("lugarId", "No existe el lugar " + lugarId));
	}

	private Organizador organizador(OrganizadorDatos datos, String contactoEmail) {
		if (datos == null) {
			return null;
		}
		try {
			Instagram.normalizar(datos.instagram());
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException("organizador.instagram", e.getMessage());
		}
		return organizadorService.obtenerOCrear(datos.nombre(), datos.instagram(), contactoEmail);
	}

	/** Solo imágenes servidas por este backend (subidas con POST /admin/media): el front solo carga esas. */
	private String imagenUrl(String url) {
		String limpia = textoONulo(url);
		if (limpia != null && !media.esUrlPropia(limpia)) {
			throw new DatosInvalidosException("imagenUrl", "La imagen tiene que subirse con POST /admin/media");
		}
		return limpia;
	}

	private static void exigirTituloConSlug(String titulo) {
		try {
			Slugs.slugify(titulo);
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException("titulo", "El título tiene que tener letras o números");
		}
	}

	private static String textoONulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}
}
