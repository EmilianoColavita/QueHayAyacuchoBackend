package com.quehay.evento.dto;

import java.time.OffsetDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CambioDestacado(
		@NotNull(message = "Indicá si el evento es destacado")
		Boolean destacado,

		@Schema(description = "Hasta cuándo (opcional; null = sin vencimiento). Se ignora si destacado es false.",
				example = "2026-12-31T23:59:00-03:00")
		OffsetDateTime destacadoHasta) {
}
