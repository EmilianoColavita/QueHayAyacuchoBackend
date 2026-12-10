package com.quehay.organizador.dto;

import com.quehay.organizador.Organizador;

/** Datos públicos del organizador (sin email ni teléfono). */
public record OrganizadorRef(String nombre, String instagram) {

	public static OrganizadorRef de(Organizador o) {
		return o == null ? null : new OrganizadorRef(o.getNombre(), o.getInstagram());
	}
}
