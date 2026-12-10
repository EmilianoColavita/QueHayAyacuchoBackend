package com.quehay.common;

/** Se traduce a 404 con ProblemDetail. */
public class RecursoNoEncontradoException extends RuntimeException {

	public RecursoNoEncontradoException(String mensaje) {
		super(mensaje);
	}
}
