package com.quehay.evento.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.quehay.common.EstadoPublicacion;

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
 * Alta o edición de un evento desde el panel. El destacado no va acá: se cambia con
 * PATCH /admin/eventos/{id}/destacado. El slug se genera al crear y no cambia al editar.
 */
@Schema(description = "Datos de un evento cargado o editado por el admin")
public record EventoAdminRequest(

		@Schema(example = "Peña folklórica en el club")
		@NotBlank(message = "El título es obligatorio")
		@Size(max = 200, message = "El título no puede superar los 200 caracteres")
		String titulo,

		@Size(max = 5000, message = "La descripción no puede superar los 5000 caracteres")
		String descripcion,

		@Schema(description = "Inicio con offset. Si horaAConfirmar es true solo se usa el día (hora de Ayacucho).",
				example = "2026-12-19T21:00:00-03:00")
		@NotNull(message = "La fecha de inicio es obligatoria")
		OffsetDateTime fechaInicio,

		@Schema(description = "Fin con offset (opcional). Se ignora si horaAConfirmar es true.")
		OffsetDateTime fechaFin,

		@Schema(description = "Se conoce el día pero no la hora. Se guarda de 00:00 a 23:59 de ese día.")
		Boolean horaAConfirmar,

		@Schema(description = "Precio en pesos (opcional). Se ignora si gratis es true.", example = "5000")
		@DecimalMin(value = "0", message = "El precio no puede ser negativo")
		@Digits(integer = 10, fraction = 2, message = "El precio no es válido")
		BigDecimal precio,

		Boolean gratis,

		@Size(max = 500, message = "El link de entradas no puede superar los 500 caracteres")
		@Pattern(regexp = "^https?://\\S+$", message = "El link de entradas tiene que ser una URL que empiece con http:// o https://")
		String linkEntradas,

		@Schema(description = "URL devuelta por POST /admin/media (o null para sacar la imagen)")
		@Size(max = 500, message = "La URL de la imagen no puede superar los 500 caracteres")
		String imagenUrl,

		@Schema(description = "Slug de la categoría (ver GET /categorias)", example = "musica")
		@NotBlank(message = "La categoría es obligatoria")
		String categoria,

		@Schema(description = "Id de un lugar existente (GET /admin/lugares); null = lugar a confirmar")
		Long lugarId,

		@Schema(description = "Quién organiza (opcional; null = sin organizador)")
		@Valid
		OrganizadorDatos organizador,

		@Schema(description = "Email de contacto (opcional, no se publica)")
		@Email(message = "El email de contacto no es válido")
		@Size(max = 255, message = "El email de contacto no puede superar los 255 caracteres")
		String contactoEmail,

		@Schema(description = "Al crear: default PUBLICADO (se puede pedir PENDIENTE). Al editar: null = no cambia.")
		EstadoPublicacion estado) {

	public boolean esHoraAConfirmar() {
		return Boolean.TRUE.equals(horaAConfirmar);
	}

	public boolean esGratis() {
		return Boolean.TRUE.equals(gratis);
	}
}
