package com.quehay.lugar.dto;

import com.quehay.lugar.Lugar;

public record LugarResumen(Long id, String slug, String nombre, String direccion, Double latitud, Double longitud,
		String imagenUrl, String googleMapsUrl) {

	public static LugarResumen de(Lugar l) {
		return new LugarResumen(l.getId(), l.getSlug(), l.getNombre(), l.getDireccion(), l.getLatitud(),
				l.getLongitud(), l.getImagenUrl(), l.getGoogleMapsUrl());
	}
}
