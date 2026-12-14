package com.quehay.propuesta.dto;

import com.quehay.common.EstadoPublicacion;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Respuesta al crear una propuesta. No incluye el slug (el evento no es público hasta que
 * se apruebe) ni el email de contacto.
 */
@Schema(description = "Propuesta recibida, pendiente de moderación")
public record PropuestaRecibida(
		Long id,
		String titulo,
		@Schema(example = "PENDIENTE") EstadoPublicacion estado,
		@Schema(description = "URL absoluta de la imagen subida, o null") String imagenUrl,
		@Schema(example = "¡Gracias! Recibimos tu evento. Lo vamos a revisar antes de publicarlo.") String mensaje) {
}
