package com.quehay.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credenciales del administrador inicial. Env: ADMIN_EMAIL, ADMIN_PASSWORD. Nunca en el repo.
 * Si están las dos, al arrancar se crea el admin (o se le actualiza la contraseña si cambió).
 */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String email, String password) {

	static final int LARGO_MINIMO_PASSWORD = 12;

	public AdminProperties {
		email = email == null || email.isBlank() ? null : email.strip().toLowerCase(java.util.Locale.ROOT);
		password = password == null || password.isEmpty() ? null : password;
		if (password != null && password.length() < LARGO_MINIMO_PASSWORD) {
			throw new IllegalArgumentException(
					"app.admin.password (ADMIN_PASSWORD) tiene que tener al menos %d caracteres".formatted(LARGO_MINIMO_PASSWORD));
		}
	}

	public boolean configurado() {
		return email != null && password != null;
	}

	@Override
	public String toString() {
		return "AdminProperties[email=" + email + "]";
	}
}
