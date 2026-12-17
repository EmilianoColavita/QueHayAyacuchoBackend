package com.quehay.propuesta;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.quehay.categoria.Categoria;
import com.quehay.categoria.CategoriaRepository;
import com.quehay.common.DatosInvalidosException;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Instagram;
import com.quehay.common.Slugs;
import com.quehay.evento.Evento;
import com.quehay.evento.EventoRepository;
import com.quehay.evento.OrigenEvento;
import com.quehay.evento.RangoFechas;
import com.quehay.lugar.LugarService;
import com.quehay.lugar.dto.PlaceGoogle;
import com.quehay.media.StorageService;
import com.quehay.media.StorageService.ArchivoGuardado;
import com.quehay.media.ValidadorImagen;
import com.quehay.media.ValidadorImagen.ImagenValidada;
import com.quehay.organizador.Organizador;
import com.quehay.organizador.OrganizadorService;
import com.quehay.propuesta.dto.LugarPropuesto;
import com.quehay.propuesta.dto.OrganizadorPropuesto;
import com.quehay.propuesta.dto.PropuestaEvento;
import com.quehay.propuesta.dto.PropuestaRecibida;

import lombok.RequiredArgsConstructor;

/**
 * Propuestas del formulario público "Publicá tu evento" (RN-QH-001): el evento nace PENDIENTE,
 * con origen FORMULARIO, y no aparece en la API pública hasta que un admin lo apruebe.
 */
@Service
@RequiredArgsConstructor
public class PropuestaService {

	static final String CARPETA_IMAGENES = "eventos";
	static final String MENSAJE_OK = "¡Gracias! Recibimos tu evento. Lo vamos a revisar antes de publicarlo.";

	private final EventoRepository eventos;
	private final CategoriaRepository categorias;
	private final OrganizadorService organizadorService;
	private final LugarService lugarService;
	private final StorageService storage;
	private final ValidadorImagen validadorImagen;
	private final Clock clock;

	@Transactional
	public PropuestaRecibida crear(PropuestaEvento datos, MultipartFile imagen) {
		// 1. Validaciones que no tocan nada (antes de guardar la imagen o crear el lugar)
		Categoria categoria = categorias.findBySlug(datos.categoria().strip())
				.orElseThrow(() -> new DatosInvalidosException("categoria",
						"La categoría '%s' no existe".formatted(datos.categoria().strip())));
		exigirTextoConSlug(datos.titulo(), "titulo", "El título tiene que tener letras o números");
		if (datos.lugar() != null) {
			exigirTextoConSlug(datos.lugar().nombre(), "lugar.nombre", "El nombre del lugar tiene que tener letras o números");
		}
		RangoFechas rango = calcularRango(datos);
		String instagram = normalizarInstagram(datos.organizador());
		ImagenValidada imagenValidada = imagen == null || imagen.isEmpty() ? null : validadorImagen.validar(imagen);

		// 2. Persistencia
		Evento evento = new Evento(datos.titulo().strip(),
				Slugs.slugUnico(datos.titulo(), eventos::existsBySlug),
				rango.inicio(), categoria, OrigenEvento.FORMULARIO);
		evento.setEstado(EstadoPublicacion.PENDIENTE);
		evento.setFechaFin(rango.fin());
		evento.setHoraAConfirmar(datos.esHoraAConfirmar());
		evento.setDescripcion(textoONulo(datos.descripcion()));
		evento.setGratis(datos.esGratis());
		evento.setPrecio(datos.esGratis() ? null : datos.precio());
		evento.setLinkEntradas(textoONulo(datos.linkEntradas()));
		evento.setContactoEmail(datos.contactoEmail().strip());
		evento.setLugar(datos.lugar() == null ? null : lugarService.obtenerOCrearDesdeGoogle(aPlace(datos.lugar())));
		evento.setOrganizador(organizador(datos.organizador(), instagram, datos.contactoEmail()));
		if (imagenValidada != null) {
			ArchivoGuardado archivo = storage.guardar(CARPETA_IMAGENES, imagenValidada.contenido(),
					imagenValidada.tipo());
			borrarSiHaceRollback(archivo);
			evento.setImagenUrl(archivo.url());
		}
		Evento guardado = eventos.save(evento);
		return new PropuestaRecibida(guardado.getId(), guardado.getTitulo(), guardado.getEstado(),
				guardado.getImagenUrl(), MENSAJE_OK);
	}

	/** Fechas con que se guarda (RN-QH-004). Una propuesta no puede ser de un evento que ya terminó. */
	RangoFechas calcularRango(PropuestaEvento datos) {
		RangoFechas rango = RangoFechas.de(datos.fechaInicio(), datos.fechaFin(), datos.esHoraAConfirmar());
		if (rango.terminaEn().isBefore(OffsetDateTime.now(clock))) {
			throw new DatosInvalidosException("fechaInicio", "El evento ya pasó: revisá la fecha");
		}
		return rango;
	}

	private static void exigirTextoConSlug(String texto, String campo, String mensaje) {
		try {
			Slugs.slugify(texto);
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException(campo, mensaje);
		}
	}

	private static String normalizarInstagram(OrganizadorPropuesto organizador) {
		if (organizador == null) {
			return null;
		}
		try {
			return Instagram.normalizar(organizador.instagram()).orElse(null);
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException("organizador.instagram", e.getMessage());
		}
	}

	/**
	 * Reutiliza el organizador si ya existe (mismo Instagram, o mismo email de contacto y nombre) sin
	 * modificar sus datos; si no, lo crea. El email que se usa es el de contacto de la propuesta.
	 */
	private Organizador organizador(OrganizadorPropuesto datos, String instagram, String contactoEmail) {
		if (datos == null) {
			return null;
		}
		return organizadorService.obtenerOCrear(datos.nombre(), instagram, contactoEmail);
	}

	private static PlaceGoogle aPlace(LugarPropuesto l) {
		return new PlaceGoogle(l.googlePlaceId(), l.nombre(), l.direccion(), l.latitud(), l.longitud(),
				l.googleMapsUrl());
	}

	/** Si la transacción no llega a confirmarse, la imagen ya guardada queda huérfana: se borra. */
	private void borrarSiHaceRollback(ArchivoGuardado archivo) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status != STATUS_COMMITTED) {
					storage.borrar(archivo.clave());
				}
			}
		});
	}

	private static String textoONulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}

}
