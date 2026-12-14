package com.quehay.common;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Normaliza un usuario de Instagram: siempre se guarda solo el usuario, sin "@" ni URL.
 * Acepta "usuario", "@usuario", "instagram.com/usuario" o "https://www.instagram.com/usuario/?igsh=…".
 */
public final class Instagram {

	private static final Pattern URL = Pattern.compile(
			"^(?:https?://)?(?:www\\.|m\\.)?(?:instagram\\.com|instagr\\.am)/([^/?#]+).*$",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern USUARIO = Pattern.compile("[a-z0-9._]{1,30}");

	private Instagram() {
	}

	/**
	 * @return el usuario normalizado (minúsculas), vacío si el texto es nulo o en blanco
	 * @throws IllegalArgumentException si no es un usuario válido de Instagram
	 */
	public static Optional<String> normalizar(String texto) {
		if (texto == null || texto.isBlank()) {
			return Optional.empty();
		}
		String usuario = texto.strip();
		Matcher url = URL.matcher(usuario);
		if (url.matches()) {
			usuario = url.group(1);
		}
		usuario = usuario.replaceFirst("^@", "").toLowerCase(Locale.ROOT);
		if (!USUARIO.matcher(usuario).matches()) {
			throw new IllegalArgumentException("El usuario de Instagram no es válido");
		}
		return Optional.of(usuario);
	}
}
