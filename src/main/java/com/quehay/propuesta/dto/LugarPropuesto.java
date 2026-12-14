package com.quehay.propuesta.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos del Place de Google Maps elegido en el front (Places Autocomplete).
 * Si ya existe un lugar con ese googlePlaceId se reutiliza tal cual (RN-QH-011).
 */
@Schema(description = "Lugar elegido en Google Maps")
public record LugarPropuesto(

		@Schema(example = "ChIJN1t_tDeuEmsRUsoyG83frY4")
		@NotBlank(message = "Falta el identificador de Google Maps del lugar")
		@Size(max = 255, message = "El identificador de Google Maps del lugar no es válido")
		String googlePlaceId,

		@Schema(example = "Club Atlético Ayacucho")
		@NotBlank(message = "El nombre del lugar es obligatorio")
		@Size(max = 150, message = "El nombre del lugar no puede superar los 150 caracteres")
		String nombre,

		@Schema(example = "Calle Alem 1050, Ayacucho, Provincia de Buenos Aires")
		@Size(max = 255, message = "La dirección no puede superar los 255 caracteres")
		String direccion,

		@Schema(example = "-37.1512")
		@DecimalMin(value = "-90", message = "La latitud no es válida")
		@DecimalMax(value = "90", message = "La latitud no es válida")
		Double latitud,

		@Schema(example = "-58.4871")
		@DecimalMin(value = "-180", message = "La longitud no es válida")
		@DecimalMax(value = "180", message = "La longitud no es válida")
		Double longitud,

		@Schema(example = "https://maps.google.com/?cid=123456789")
		@Size(max = 500, message = "El link de Google Maps no puede superar los 500 caracteres")
		@Pattern(regexp = "^https://\\S+$", message = "El link de Google Maps tiene que empezar con https://")
		String googleMapsUrl) {
}
