package com.quehay.lugar.dto;

import com.quehay.lugar.Lugar;

/** Lugar embebido en EventoDetalle (con datos para el mapa). */
public record LugarUbicacion(String slug, String nombre, String direccion, Double latitud, Double longitud,
		String googleMapsUrl) {

	public static LugarUbicacion de(Lugar l) {
		return l == null ? null
				: new LugarUbicacion(l.getSlug(), l.getNombre(), l.getDireccion(), l.getLatitud(), l.getLongitud(),
						l.getGoogleMapsUrl());
	}
}
