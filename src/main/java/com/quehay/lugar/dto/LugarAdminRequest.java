package com.quehay.lugar.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta o edición de un lugar desde el panel. El slug se genera al crear y no cambia al editar. */
@Schema(description = "Datos de un lugar cargado o editado por el admin")
public record LugarAdminRequest(

		@Schema(example = "Teatro Español")
		@NotBlank(message = "El nombre es obligatorio")
		@Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
		String nombre,

		@Size(max = 5000, message = "La descripción no puede superar los 5000 caracteres")
		String descripcion,

		@Schema(example = "Calle Alem 1050, Ayacucho")
		@Size(max = 255, message = "La dirección no puede superar los 255 caracteres")
		String direccion,

		@DecimalMin(value = "-90", message = "La latitud no es válida")
		@DecimalMax(value = "90", message = "La latitud no es válida")
		Double latitud,

		@DecimalMin(value = "-180", message = "La longitud no es válida")
		@DecimalMax(value = "180", message = "La longitud no es válida")
		Double longitud,

		@Schema(description = "URL devuelta por POST /admin/media (o null)")
		@Size(max = 500, message = "La URL de la imagen no puede superar los 500 caracteres")
		String imagenUrl,

		@Schema(description = "Acepta 'usuario', '@usuario' o el link al perfil; se guarda solo el usuario.")
		@Size(max = 200, message = "El Instagram no es válido")
		String instagram,

		@Schema(description = "Place ID de Google Maps (opcional, único)")
		@Size(max = 255, message = "El identificador de Google Maps no es válido")
		String googlePlaceId,

		@Size(max = 500, message = "El link de Google Maps no puede superar los 500 caracteres")
		@Pattern(regexp = "^https://\\S+$", message = "El link de Google Maps tiene que empezar con https://")
		String googleMapsUrl) {
}
