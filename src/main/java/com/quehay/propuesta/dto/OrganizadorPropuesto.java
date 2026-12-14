package com.quehay.propuesta.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Quién organiza el evento. Lo que se publica es solo nombre e instagram.
 * Si ya existe un organizador con el mismo Instagram, o con el mismo email (el contactoEmail de la
 * propuesta) y el mismo nombre, se reutiliza sin modificar sus datos.
 */
@Schema(description = "Organizador del evento. Se reutiliza uno existente si coincide el Instagram, "
		+ "o el email de contacto y el nombre (sin distinguir mayúsculas ni acentos); sus datos no se modifican.")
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
