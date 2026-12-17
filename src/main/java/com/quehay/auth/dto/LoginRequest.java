package com.quehay.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(

		@Schema(example = "admin@example.com")
		@NotBlank(message = "El email es obligatorio")
		@Size(max = 255, message = "El email no puede superar los 255 caracteres")
		String email,

		@NotBlank(message = "La contraseña es obligatoria")
		@Size(max = 200, message = "La contraseña no puede superar los 200 caracteres")
		String password) {

	/** No mostrar la contraseña en logs. */
	@Override
	public String toString() {
		return "LoginRequest[email=" + email + "]";
	}
}
