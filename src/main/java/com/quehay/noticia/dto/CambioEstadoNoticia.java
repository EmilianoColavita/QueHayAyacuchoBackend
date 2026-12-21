package com.quehay.noticia.dto;

import com.quehay.common.EstadoPublicacion;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "PUBLICADO la publica (si no tenía fecha, con fecha de ahora); PENDIENTE o RECHAZADO la ocultan")
public record CambioEstadoNoticia(
		@Schema(example = "PUBLICADO")
		@NotNull(message = "El estado es obligatorio")
		EstadoPublicacion estado) {
}
