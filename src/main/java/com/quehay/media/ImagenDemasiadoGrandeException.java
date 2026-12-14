package com.quehay.media;

import org.springframework.http.HttpStatus;

import com.quehay.common.DatosInvalidosException;

/** La imagen supera el tamaño máximo. Se traduce a 413 con errores.imagen. */
public class ImagenDemasiadoGrandeException extends DatosInvalidosException {

	public ImagenDemasiadoGrandeException(String mensaje) {
		super("imagen", mensaje, HttpStatus.CONTENT_TOO_LARGE);
	}
}
