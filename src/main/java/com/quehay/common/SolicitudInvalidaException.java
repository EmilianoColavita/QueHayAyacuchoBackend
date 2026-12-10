package com.quehay.common;

/** Error de reglas de negocio sobre los datos recibidos. Se traduce a 400 con ProblemDetail. */
public class SolicitudInvalidaException extends RuntimeException {

	public SolicitudInvalidaException(String mensaje) {
		super(mensaje);
	}
}
