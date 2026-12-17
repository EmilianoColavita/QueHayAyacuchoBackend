package com.quehay.organizador.dto;

import com.quehay.organizador.Organizador;

/** Organizador completo, solo para el panel de admin (incluye datos de contacto). */
public record OrganizadorAdmin(Long id, String nombre, String email, String telefono, String instagram) {

	public static OrganizadorAdmin de(Organizador o) {
		return o == null ? null : new OrganizadorAdmin(o.getId(), o.getNombre(), o.getEmail(), o.getTelefono(),
				o.getInstagram());
	}
}
