package com.quehay.propuesta;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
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
import com.quehay.common.Fechas;
import com.quehay.common.Instagram;
import com.quehay.common.Slugs;
import com.quehay.evento.Evento;
import com.quehay.evento.EventoRepository;
import com.quehay.evento.OrigenEvento;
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
	static final LocalTime FIN_DEL_DIA = LocalTime.of(23, 59);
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
		Rango rango = calcularRango(datos);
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

	/**
	 * Hora a confirmar: se guarda el día completo (00:00 a 23:59, hora de Ayacucho) para que el
	 * evento no "termine" a las 00:00 y desaparezca de los listados.
	 */
	Rango calcularRango(PropuestaEvento datos) {
		OffsetDateTime inicio;
		OffsetDateTime fin;
		if (datos.esHoraAConfirmar()) {
			LocalDate dia = datos.fechaInicio().atZoneSameInstant(Fechas.ZONA).toLocalDate();
			inicio = dia.atStartOfDay(Fechas.ZONA).toOffsetDateTime();
			fin = dia.atTime(FIN_DEL_DIA).atZone(Fechas.ZONA).toOffsetDateTime();
		} else {
			inicio = datos.fechaInicio();
			fin = datos.fechaFin();
			if (fin != null && fin.isBefore(inicio)) {
				throw new DatosInvalidosException("fechaFin", "La fecha de fin no puede ser anterior a la de inicio");
			}
		}
		OffsetDateTime terminaEn = fin != null ? fin : inicio;
		if (terminaEn.isBefore(OffsetDateTime.now(clock))) {
			throw new DatosInvalidosException("fechaInicio", "El evento ya pasó: revisá la fecha");
		}
		return new Rango(inicio, fin);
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

	record Rango(OffsetDateTime inicio, OffsetDateTime fin) {
	}
}
