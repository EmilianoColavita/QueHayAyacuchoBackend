package com.quehay.common;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Generación de slugs: sin tildes, minúsculas, palabras separadas por guiones.
 * Para unicidad se agrega sufijo -2, -3, ... si el slug ya existe.
 */
public final class Slugs {

	private static final int LARGO_MAXIMO = 200;

	private Slugs() {
	}

	public static String slugify(String texto) {
		if (texto == null || texto.isBlank()) {
			throw new IllegalArgumentException("No se puede generar un slug a partir de un texto vacío");
		}
		String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "");
		String slug = sinTildes.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("(^-+|-+$)", "");
		if (slug.length() > LARGO_MAXIMO) {
			slug = slug.substring(0, LARGO_MAXIMO).replaceAll("-+$", "");
		}
		if (slug.isEmpty()) {
			throw new IllegalArgumentException("El texto no contiene caracteres válidos para un slug");
		}
		return slug;
	}

	/**
	 * Devuelve un slug único para el texto dado.
	 *
	 * @param existe indica si un slug ya está en uso (normalmente {@code repository::existsBySlug})
	 */
	public static String slugUnico(String texto, Predicate<String> existe) {
		String base = slugify(texto);
		String candidato = base;
		int sufijo = 2;
		while (existe.test(candidato)) {
			candidato = base + "-" + sufijo++;
		}
		return candidato;
	}
}
