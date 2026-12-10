package com.quehay.categoria.dto;

import com.quehay.categoria.Categoria;

/** Categoría embebida en otras respuestas (p. ej. EventoResumen). */
public record CategoriaRef(String slug, String nombre, String icono) {

	public static CategoriaRef de(Categoria c) {
		return c == null ? null : new CategoriaRef(c.getSlug(), c.getNombre(), c.getIcono());
	}
}
