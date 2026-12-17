package com.quehay.media.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record MediaSubida(
		@Schema(description = "URL absoluta y pública de la imagen, para usar como imagenUrl",
				example = "http://localhost:8080/media/admin/3f2a1c9e-7b1d-4c55-9a3e-0d2f1b8c6e47.jpg")
		String url) {
}
