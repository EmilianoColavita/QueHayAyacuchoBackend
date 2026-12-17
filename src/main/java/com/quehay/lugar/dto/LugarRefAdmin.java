package com.quehay.lugar.dto;

import com.quehay.lugar.Lugar;

/** Lugar embebido en un evento del panel de admin: con id, para poder volver a elegirlo al editar. */
public record LugarRefAdmin(Long id, String slug, String nombre) {

	public static LugarRefAdmin de(Lugar l) {
		return l == null ? null : new LugarRefAdmin(l.getId(), l.getSlug(), l.getNombre());
	}
}
