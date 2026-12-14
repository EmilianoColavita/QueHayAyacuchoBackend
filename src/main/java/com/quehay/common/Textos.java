package com.quehay.common;

import java.text.Normalizer;
import java.util.Locale;

/** Normalizaciones de texto para comparar datos que escribe la gente. */
public final class Textos {

	private Textos() {
	}

	/** Minúsculas, sin acentos, espacios colapsados y sin espacios en los extremos. Null si queda vacío. */
	public static String normalizarNombre(String texto) {
		if (texto == null) {
			return null;
		}
		String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		String normalizado = sinAcentos.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").strip();
		return normalizado.isEmpty() ? null : normalizado;
	}

	/** Minúsculas y sin espacios. Null si queda vacío. */
	public static String normalizarEmail(String email) {
		if (email == null) {
			return null;
		}
		String normalizado = email.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
		return normalizado.isEmpty() ? null : normalizado;
	}
}
