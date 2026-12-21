package com.quehay.noticia.dto;

import java.time.OffsetDateTime;

import com.quehay.common.EstadoPublicacion;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Alta o edición de una noticia desde el panel. El slug se genera al crear y no cambia al editar. */
@Schema(description = "Datos de una noticia cargada o editada por el admin")
public record NoticiaAdminRequest(

		@Schema(example = "Abrió la inscripción a los talleres de verano")
		@NotBlank(message = "El título es obligatorio")
		@Size(max = 200, message = "El título no puede superar los 200 caracteres")
		String titulo,

		@Size(max = 500, message = "El resumen no puede superar los 500 caracteres")
		String resumen,

		@Size(max = 50000, message = "El contenido no puede superar los 50000 caracteres")
		String contenido,

		@Schema(description = "URL devuelta por POST /admin/media (o null)")
		@Size(max = 500, message = "La URL de la imagen no puede superar los 500 caracteres")
		String imagenUrl,

		@Schema(description = "Fecha de publicación (con offset). Puede ser futura para programarla. "
				+ "Si queda PUBLICADO sin fecha, se usa la que tenía o, si no tenía, ahora.")
		OffsetDateTime publicadaEn,

		@Schema(description = "Al crear: null = PUBLICADO. Al editar: null = no cambia.")
		EstadoPublicacion estado) {
}
