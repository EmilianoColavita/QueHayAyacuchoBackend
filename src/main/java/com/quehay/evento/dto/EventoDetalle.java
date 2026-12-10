package com.quehay.evento.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.quehay.categoria.dto.CategoriaRef;
import com.quehay.lugar.dto.LugarUbicacion;
import com.quehay.organizador.dto.OrganizadorRef;

/** EventoResumen + descripción, link de entradas, lugar con ubicación y organizador. */
public record EventoDetalle(
		Long id,
		String slug,
		String titulo,
		OffsetDateTime fechaInicio,
		OffsetDateTime fechaFin,
		boolean horaAConfirmar,
		BigDecimal precio,
		boolean gratis,
		String imagenUrl,
		boolean destacado,
		CategoriaRef categoria,
		LugarUbicacion lugar,
		String descripcion,
		String linkEntradas,
		OrganizadorRef organizador) {
}
