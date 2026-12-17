package com.quehay.evento.dto;

import com.quehay.common.EstadoPublicacion;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Moderación: PUBLICADO aprueba, RECHAZADO rechaza, PENDIENTE lo vuelve a la cola")
public record CambioEstado(
		@Schema(example = "PUBLICADO")
		@NotNull(message = "El estado es obligatorio")
		EstadoPublicacion estado) {
}
