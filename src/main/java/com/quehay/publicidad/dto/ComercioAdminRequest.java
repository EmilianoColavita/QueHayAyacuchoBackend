package com.quehay.publicidad.dto;

import java.time.LocalDate;
import java.util.List;

import com.quehay.publicidad.DestinoTipo;
import com.quehay.publicidad.Espacio;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Alta o edición (reemplazo completo) de un comercio. Los opcionales que vienen null toman un valor por
 * defecto: abonoMensual = precio de lista del espacio, vigenteDesde = hoy, activo = true, bonificado = false.
 */
@Schema(description = "Datos de un comercio cargado o editado por el admin")
public record ComercioAdminRequest(

		@Schema(example = "Panadería La Espiga")
		@NotBlank(message = "El nombre es obligatorio")
		@Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
		String nombre,

		@Schema(example = "Panadería")
		@NotBlank(message = "El rubro es obligatorio")
		@Size(max = 80, message = "El rubro no puede superar los 80 caracteres")
		String rubro,

		@Schema(example = "Tortitas negras recién hechas")
		@NotBlank(message = "El texto del anuncio es obligatorio")
		@Size(max = 60, message = "El texto del anuncio no puede superar los 60 caracteres")
		String texto,

		@NotNull(message = "El tipo de destino es obligatorio")
		DestinoTipo destinoTipo,

		@Schema(description = "URL http(s). Con WHATSAPP también acepta un número (se arma https://wa.me/<número>); "
				+ "con INSTAGRAM, un usuario o @usuario (se arma https://www.instagram.com/<usuario>/).",
				example = "https://wa.me/5492296123456")
		@NotBlank(message = "El destino es obligatorio")
		@Size(max = 500, message = "El destino no puede superar los 500 caracteres")
		String destinoUrl,

		@NotNull(message = "El espacio es obligatorio")
		Espacio espacio,

		@Schema(description = "Slugs de categorías a las que apunta (vacío o null = general)")
		List<String> categorias,

		@Schema(description = "URL devuelta por POST /admin/media")
		@Size(max = 500, message = "La URL del logo no puede superar los 500 caracteres")
		String logoUrl,

		@Schema(description = "URL devuelta por POST /admin/media")
		@Size(max = 500, message = "La URL de la imagen no puede superar los 500 caracteres")
		String imagenUrl,

		@Schema(description = "Pesos enteros por mes (null = precio de lista del espacio)", example = "25000")
		@PositiveOrZero(message = "El abono mensual no puede ser negativo")
		Integer abonoMensual,

		@Schema(description = "Primer día que se muestra (null = hoy)", example = "2027-01-01")
		LocalDate vigenteDesde,

		@Schema(description = "Último día pago, inclusive. Null al crear: si es bonificado, un mes desde vigenteDesde; "
				+ "si no, queda sin vigencia hasta registrar el primer pago.", example = "2027-01-31")
		LocalDate vigenteHasta,

		Boolean bonificado,

		Boolean activo,

		@Size(max = 2000, message = "Las notas no pueden superar los 2000 caracteres")
		String notas) {
}
