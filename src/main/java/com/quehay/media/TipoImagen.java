package com.quehay.media;

import java.util.Arrays;
import java.util.Optional;

/**
 * Formatos de imagen aceptados. El tipo se detecta por el contenido del archivo
 * (firma o "magic bytes"), nunca por la extensión ni por el Content-Type que manda el cliente.
 */
public enum TipoImagen {

	JPEG("jpg", "image/jpeg"),
	PNG("png", "image/png"),
	WEBP("webp", "image/webp");

	private static final byte[] FIRMA_JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
	private static final byte[] FIRMA_PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };
	private static final byte[] RIFF = { 'R', 'I', 'F', 'F' };
	private static final byte[] WEBP_TAG = { 'W', 'E', 'B', 'P' };

	private final String extension;
	private final String mediaType;

	TipoImagen(String extension, String mediaType) {
		this.extension = extension;
		this.mediaType = mediaType;
	}

	public String extension() {
		return extension;
	}

	public String mediaType() {
		return mediaType;
	}

	/** Detecta el formato a partir de los primeros bytes del archivo. */
	public static Optional<TipoImagen> detectar(byte[] contenido) {
		if (contenido == null) {
			return Optional.empty();
		}
		if (empiezaCon(contenido, 0, FIRMA_JPEG)) {
			return Optional.of(JPEG);
		}
		if (empiezaCon(contenido, 0, FIRMA_PNG)) {
			return Optional.of(PNG);
		}
		if (empiezaCon(contenido, 0, RIFF) && empiezaCon(contenido, 8, WEBP_TAG)) {
			return Optional.of(WEBP);
		}
		return Optional.empty();
	}

	private static boolean empiezaCon(byte[] contenido, int desde, byte[] firma) {
		if (contenido.length < desde + firma.length) {
			return false;
		}
		return Arrays.equals(contenido, desde, desde + firma.length, firma, 0, firma.length);
	}
}
