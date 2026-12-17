package com.quehay.evento.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Organizador del evento. Se reutiliza uno existente si coincide el Instagram, o el email "
		+ "de contacto del evento y el nombre; sus datos no se modifican. Si no, se crea.")
public record OrganizadorDatos(

		@Schema(example = "Club Atlético Ayacucho")
		@NotBlank(message = "El nombre del organizador es obligatorio")
		@Size(max = 150, message = "El nombre del organizador no puede superar los 150 caracteres")
		String nombre,

		@Schema(description = "Acepta 'usuario', '@usuario' o el link al perfil; se guarda solo el usuario.",
				example = "@clubayacucho")
		@Size(max = 200, message = "El Instagram del organizador no es válido")
		String instagram) {
}
