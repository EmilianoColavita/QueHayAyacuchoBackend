package com.quehay.evento.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.quehay.categoria.dto.CategoriaRef;
import com.quehay.lugar.dto.LugarRef;

public record EventoResumen(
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
		LugarRef lugar) {
}
