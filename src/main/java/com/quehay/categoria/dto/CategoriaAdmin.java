package com.quehay.categoria.dto;

import com.quehay.categoria.Categoria;

/** Categoría para el panel de admin, con la cantidad de eventos (en cualquier estado) que la usan. */
public record CategoriaAdmin(Long id, String slug, String nombre, String icono, long cantidadEventos) {

	public static CategoriaAdmin de(Categoria c, long cantidadEventos) {
		return new CategoriaAdmin(c.getId(), c.getSlug(), c.getNombre(), c.getIcono(), cantidadEventos);
	}
}
