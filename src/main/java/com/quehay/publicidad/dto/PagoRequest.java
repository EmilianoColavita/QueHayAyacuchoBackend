package com.quehay.publicidad.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.PositiveOrZero;

/** Registro de un cobro (botón "Cobrado"). Todo opcional: monto = abono mensual, fecha = hoy. */
@Schema(description = "Datos del cobro (opcionales)")
public record PagoRequest(
		@Schema(description = "Pesos enteros (null = abono mensual del comercio)", example = "25000")
		@PositiveOrZero(message = "El monto no puede ser negativo")
		Integer monto,

		@Schema(description = "Día del cobro (null = hoy)", example = "2027-01-05")
		LocalDate fecha) {
}
