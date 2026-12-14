package com.quehay.propuesta.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos de una propuesta del formulario público "Publicá tu evento" (parte "datos" del multipart, JSON).
 * Campos como estado, destacado u origen no existen acá: los fija el backend.
 */
@Schema(description = "Datos del evento propuesto. Va como parte 'datos' (application/json) del multipart.")
public record PropuestaEvento(

		@Schema(example = "Peña folklórica en el club")
		@NotBlank(message = "El título es obligatorio")
		@Size(max = 200, message = "El título no puede superar los 200 caracteres")
		String titulo,

		@Schema(example = "Música en vivo, empanadas y baile.")
		@Size(max = 5000, message = "La descripción no puede superar los 5000 caracteres")
		String descripcion,

		@Schema(description = "Inicio con offset. Si horaAConfirmar es true solo se usa el día (hora de Ayacucho).",
				example = "2026-12-19T21:00:00-03:00")
		@NotNull(message = "La fecha de inicio es obligatoria")
		OffsetDateTime fechaInicio,

		@Schema(description = "Fin con offset (opcional). Se ignora si horaAConfirmar es true.",
				example = "2026-12-20T01:00:00-03:00")
		OffsetDateTime fechaFin,

		@Schema(description = "Se conoce el día pero no la hora. Se guarda de 00:00 a 23:59 de ese día.")
		Boolean horaAConfirmar,

		@Schema(description = "Precio en pesos (opcional). Se ignora si gratis es true.", example = "5000")
		@DecimalMin(value = "0", message = "El precio no puede ser negativo")
		@Digits(integer = 10, fraction = 2, message = "El precio no es válido")
		BigDecimal precio,

		@Schema(description = "true si la entrada es libre y gratuita")
		Boolean gratis,

		@Schema(example = "https://entradas.example.com/pena")
		@Size(max = 500, message = "El link de entradas no puede superar los 500 caracteres")
		@Pattern(regexp = "^https?://\\S+$", message = "El link de entradas tiene que ser una URL que empiece con http:// o https://")
		String linkEntradas,

		@Schema(description = "Slug de la categoría (ver GET /categorias)", example = "musica")
		@NotBlank(message = "La categoría es obligatoria")
		String categoria,

		@Schema(description = "Lugar elegido en Google Maps (opcional: null = lugar a confirmar)")
		@Valid
		LugarPropuesto lugar,

		@Schema(description = "Quién organiza (opcional)")
		@Valid
		OrganizadorPropuesto organizador,

		@Schema(description = "Email para que el equipo se contacte por la propuesta. No se publica.",
				example = "organizador@example.com")
		@NotBlank(message = "El email de contacto es obligatorio")
		@Email(message = "El email de contacto no es válido")
		@Size(max = 255, message = "El email de contacto no puede superar los 255 caracteres")
		String contactoEmail) {

	public boolean esHoraAConfirmar() {
		return Boolean.TRUE.equals(horaAConfirmar);
	}

	public boolean esGratis() {
		return Boolean.TRUE.equals(gratis);
	}
}
