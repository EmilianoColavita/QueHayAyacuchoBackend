package com.quehay.lugar.dto;

import java.time.OffsetDateTime;

import com.quehay.common.Fechas;
import com.quehay.lugar.Lugar;

/** Lugar completo para el panel de admin (incluye los que todavía no tienen eventos publicados). */
public record LugarAdmin(Long id, String slug, String nombre, String descripcion, String direccion, Double latitud,
		Double longitud, String imagenUrl, String instagram, String googlePlaceId, String googleMapsUrl,
		OffsetDateTime actualizadoEn) {

	public static LugarAdmin de(Lugar l) {
		return new LugarAdmin(l.getId(), l.getSlug(), l.getNombre(), l.getDescripcion(), l.getDireccion(),
				l.getLatitud(), l.getLongitud(), l.getImagenUrl(), l.getInstagram(), l.getGooglePlaceId(),
				l.getGoogleMapsUrl(), Fechas.enZonaLocal(l.getActualizadoEn()));
	}
}
