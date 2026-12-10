package com.quehay.categoria.dto;

import com.quehay.categoria.Categoria;

public record CategoriaResponse(Long id, String slug, String nombre, String icono) {

	public static CategoriaResponse de(Categoria c) {
		return new CategoriaResponse(c.getId(), c.getSlug(), c.getNombre(), c.getIcono());
	}
}
