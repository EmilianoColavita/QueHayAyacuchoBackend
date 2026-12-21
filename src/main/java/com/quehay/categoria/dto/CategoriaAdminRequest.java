package com.quehay.categoria.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta o edición de una categoría. El slug se genera al crear y no cambia al editar. */
@Schema(description = "Datos de una categoría cargada o editada por el admin")
public record CategoriaAdminRequest(

		@Schema(example = "Cine")
		@NotBlank(message = "El nombre es obligatorio")
		@Size(max = 80, message = "El nombre no puede superar los 80 caracteres")
		String nombre,

		@Schema(description = "Nombre de un ícono de lucide en kebab-case (opcional)", example = "clapperboard")
		@Size(max = 50, message = "El ícono no puede superar los 50 caracteres")
		@Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$",
				message = "El ícono tiene que ser un nombre de lucide en minúsculas con guiones (p. ej. clapperboard)")
		String icono) {
}
