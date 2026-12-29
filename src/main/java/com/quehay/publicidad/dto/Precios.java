package com.quehay.publicidad.dto;

import com.quehay.publicidad.PreciosPublicidad;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Precios de la publicidad, en pesos enteros por mes (eventoDestacado: por evento). Es la respuesta de
 * GET /publicidad/precios y GET /admin/publicidad/precios y el cuerpo de PUT /admin/publicidad/precios.
 */
@Schema(description = "Precios de la publicidad (pesos enteros)")
public record Precios(
		@Schema(example = "45000")
		@NotNull(message = "El precio de destacado arriba es obligatorio")
		@PositiveOrZero(message = "El precio de destacado arriba no puede ser negativo")
		Integer destacadoArriba,

		@Schema(example = "25000")
		@NotNull(message = "El precio de entre eventos es obligatorio")
		@PositiveOrZero(message = "El precio de entre eventos no puede ser negativo")
		Integer entreEventos,

		@Schema(example = "12000")
		@NotNull(message = "El precio de vidriera es obligatorio")
		@PositiveOrZero(message = "El precio de vidriera no puede ser negativo")
		Integer vidriera,

		@Schema(example = "6000")
		@NotNull(message = "El precio del evento destacado es obligatorio")
		@PositiveOrZero(message = "El precio del evento destacado no puede ser negativo")
		Integer eventoDestacado,

		@Schema(example = "true")
		@NotNull(message = "Indicá si el primer mes es bonificado")
		Boolean primerMesBonificado,

		@Schema(description = "Máximo de eventos destacados que comparten un mismo día", example = "2")
		@NotNull(message = "El cupo de destacados por día es obligatorio")
		@PositiveOrZero(message = "El cupo de destacados por día no puede ser negativo")
		@Max(value = 50, message = "El cupo de destacados por día no puede superar 50")
		Integer cupoDestacadosPorDia) {

	public static Precios de(PreciosPublicidad p) {
		return new Precios(p.getDestacadoArriba(), p.getEntreEventos(), p.getVidriera(), p.getEventoDestacado(),
				p.isPrimerMesBonificado(), p.getCupoDestacadosPorDia());
	}
}
