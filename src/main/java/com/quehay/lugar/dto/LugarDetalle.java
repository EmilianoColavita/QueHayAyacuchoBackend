package com.quehay.lugar.dto;

import java.util.List;

import com.quehay.evento.dto.EventoResumen;

public record LugarDetalle(Long id, String slug, String nombre, String descripcion, String direccion,
		Double latitud, Double longitud, String imagenUrl, String instagram, String googleMapsUrl,
		long cantidadProximosEventos, List<EventoResumen> proximosEventos) {
}
