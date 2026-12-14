package com.quehay.media;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Valida una imagen subida: tamaño máximo (5 MB) y formato real JPG, PNG o WebP,
 * detectado por el contenido. La medida (1200×630 recomendada) no se exige: el back no recorta.
 */
@Component
public class ValidadorImagen {

	private final long tamanoMaximo;

	public ValidadorImagen(MediaProperties props) {
		this.tamanoMaximo = props.tamanoMaximo().toBytes();
	}

	public ImagenValidada validar(MultipartFile archivo) {
		if (archivo == null || archivo.isEmpty()) {
			throw new ImagenInvalidaException("La imagen está vacía");
		}
		if (archivo.getSize() > tamanoMaximo) {
			throw new ImagenDemasiadoGrandeException(mensajeTamano());
		}
		byte[] contenido;
		try {
			contenido = archivo.getBytes();
		} catch (IOException e) {
			throw new UncheckedIOException("No se pudo leer la imagen subida", e);
		}
		if (contenido.length > tamanoMaximo) {
			throw new ImagenDemasiadoGrandeException(mensajeTamano());
		}
		TipoImagen tipo = TipoImagen.detectar(contenido)
				.orElseThrow(() -> new ImagenInvalidaException("La imagen tiene que ser JPG, PNG o WebP"));
		return new ImagenValidada(contenido, tipo);
	}

	public String mensajeTamano() {
		return "La imagen no puede superar los %d MB".formatted(tamanoMaximo / (1024 * 1024));
	}

	public record ImagenValidada(byte[] contenido, TipoImagen tipo) {
	}
}
