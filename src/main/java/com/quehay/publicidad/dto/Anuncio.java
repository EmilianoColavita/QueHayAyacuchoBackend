package com.quehay.publicidad.dto;

import com.quehay.publicidad.Comercio;
import com.quehay.publicidad.Espacio;

import io.swagger.v3.oas.annotations.media.Schema;

/** Anuncio público. Nunca lleva el destino ni montos: el destino sale solo por POST /anuncios/{id}/clic. */
@Schema(description = "Anuncio de un comercio vigente")
public record Anuncio(
		Long id,
		@Schema(description = "Nombre del comercio", example = "Panadería La Espiga") String comercio,
		@Schema(example = "Panadería") String rubro,
		@Schema(description = "Texto corto (hasta 60 caracteres)", example = "Tortitas negras recién hechas") String texto,
		Espacio espacio,
		@Schema(nullable = true) String logoUrl,
		@Schema(nullable = true) String imagenUrl) {

	public static Anuncio de(Comercio c) {
		return new Anuncio(c.getId(), c.getNombre(), c.getRubro(), c.getTexto(), c.getEspacio(), c.getLogoUrl(),
				c.getImagenUrl());
	}
}
