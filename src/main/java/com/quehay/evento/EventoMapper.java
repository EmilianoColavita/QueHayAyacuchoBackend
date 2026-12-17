package com.quehay.evento;

import java.time.OffsetDateTime;

import com.quehay.categoria.dto.CategoriaRef;
import com.quehay.common.Fechas;
import com.quehay.evento.dto.EventoAdmin;
import com.quehay.evento.dto.EventoDetalle;
import com.quehay.evento.dto.EventoResumen;
import com.quehay.lugar.dto.LugarRef;
import com.quehay.lugar.dto.LugarRefAdmin;
import com.quehay.lugar.dto.LugarUbicacion;
import com.quehay.organizador.dto.OrganizadorAdmin;
import com.quehay.organizador.dto.OrganizadorRef;

/** Entidad → DTO. "destacado" refleja si el destacado sigue vigente en el instante dado. */
public final class EventoMapper {

	private EventoMapper() {
	}

	public static EventoResumen aResumen(Evento e, OffsetDateTime ahora) {
		return new EventoResumen(
				e.getId(),
				e.getSlug(),
				e.getTitulo(),
				Fechas.enZonaLocal(e.getFechaInicio()),
				Fechas.enZonaLocal(e.getFechaFin()),
				e.isHoraAConfirmar(),
				e.getPrecio(),
				e.isGratis(),
				e.getImagenUrl(),
				e.isDestacadoVigente(ahora),
				CategoriaRef.de(e.getCategoria()),
				LugarRef.de(e.getLugar()));
	}

	/** Para el panel de admin: todos los campos, incluidos los que no son públicos. */
	public static EventoAdmin aAdmin(Evento e, OffsetDateTime ahora) {
		return new EventoAdmin(
				e.getId(),
				e.getSlug(),
				e.getTitulo(),
				e.getDescripcion(),
				Fechas.enZonaLocal(e.getFechaInicio()),
				Fechas.enZonaLocal(e.getFechaFin()),
				e.isHoraAConfirmar(),
				e.getPrecio(),
				e.isGratis(),
				e.getLinkEntradas(),
				e.getImagenUrl(),
				e.getEstado(),
				e.isDestacado(),
				Fechas.enZonaLocal(e.getDestacadoHasta()),
				e.isDestacadoVigente(ahora),
				e.getOrigen(),
				e.getOrigenRef(),
				e.getContactoEmail(),
				CategoriaRef.de(e.getCategoria()),
				LugarRefAdmin.de(e.getLugar()),
				OrganizadorAdmin.de(e.getOrganizador()),
				Fechas.enZonaLocal(e.getCreadoEn()),
				Fechas.enZonaLocal(e.getActualizadoEn()));
	}

	public static EventoDetalle aDetalle(Evento e, OffsetDateTime ahora) {
		return new EventoDetalle(
				e.getId(),
				e.getSlug(),
				e.getTitulo(),
				Fechas.enZonaLocal(e.getFechaInicio()),
				Fechas.enZonaLocal(e.getFechaFin()),
				e.isHoraAConfirmar(),
				e.getPrecio(),
				e.isGratis(),
				e.getImagenUrl(),
				e.isDestacadoVigente(ahora),
				CategoriaRef.de(e.getCategoria()),
				LugarUbicacion.de(e.getLugar()),
				e.getDescripcion(),
				e.getLinkEntradas(),
				OrganizadorRef.de(e.getOrganizador()));
	}
}
