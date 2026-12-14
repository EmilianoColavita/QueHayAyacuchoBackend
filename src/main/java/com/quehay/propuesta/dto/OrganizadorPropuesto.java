package com.quehay.propuesta.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Quién organiza el evento. Lo que se publica es solo nombre e instagram. */
@Schema(description = "Organizador del evento")
public record OrganizadorPropuesto(

		@Schema(example = "Club Atlético Ayacucho")
		@NotBlank(message = "El nombre del organizador es obligatorio")
		@Size(max = 150, message = "El nombre del organizador no puede superar los 150 caracteres")
		String nombre,

		@Schema(description = "Usuario de Instagram. Acepta 'usuario', '@usuario' o el link al perfil; se guarda solo el usuario.",
				example = "@clubayacucho")
		@Size(max = 200, message = "El Instagram del organizador no es válido")
		String instagram) {
}
