package com.quehay.publicidad.dto;

import java.time.LocalDate;

import com.quehay.publicidad.Pago;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Pago de un abono")
public record PagoAdmin(
		Long id,
		@Schema(description = "Pesos enteros", example = "25000") int monto,
		LocalDate fecha,
		@Schema(description = "vigenteHasta del comercio que dejó este pago") LocalDate periodoHasta) {

	public static PagoAdmin de(Pago p) {
		return new PagoAdmin(p.getId(), p.getMonto(), p.getFecha(), p.getPeriodoHasta());
	}
}
