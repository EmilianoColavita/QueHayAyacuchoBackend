package com.quehay.media;

import com.quehay.common.DatosInvalidosException;

/** Formato de imagen no aceptado o archivo vacío. Se traduce a 400 con errores.imagen. */
public class ImagenInvalidaException extends DatosInvalidosException {

	public ImagenInvalidaException(String mensaje) {
		super("imagen", mensaje);
	}
}
