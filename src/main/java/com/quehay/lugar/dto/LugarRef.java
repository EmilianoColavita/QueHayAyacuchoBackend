package com.quehay.lugar.dto;

import com.quehay.lugar.Lugar;

/** Lugar embebido en EventoResumen. */
public record LugarRef(String slug, String nombre) {

	public static LugarRef de(Lugar l) {
		return l == null ? null : new LugarRef(l.getSlug(), l.getNombre());
	}
}
