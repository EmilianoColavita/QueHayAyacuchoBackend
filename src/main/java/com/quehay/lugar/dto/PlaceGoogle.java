package com.quehay.lugar.dto;

/** Datos de un lugar elegido en Google Maps (Places Autocomplete del front). */
public record PlaceGoogle(String googlePlaceId, String nombre, String direccion, Double latitud, Double longitud,
		String googleMapsUrl) {
}
