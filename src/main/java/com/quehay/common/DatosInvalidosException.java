package com.quehay.common;

import java.util.Map;

import org.springframework.http.HttpStatus;

/**
 * Error de validación de reglas de negocio sobre un campo concreto (lo que Bean Validation no
 * cubre, p. ej. una categoría que no existe). Se traduce a ProblemDetail con
 * "errores": { campo: mensaje }, por defecto con 400.
 */
public class DatosInvalidosException extends RuntimeException {

	private final transient Map<String, String> errores;
	private final HttpStatus status;

	public DatosInvalidosException(String campo, String mensaje) {
		this(campo, mensaje, HttpStatus.BAD_REQUEST);
	}

	protected DatosInvalidosException(String campo, String mensaje, HttpStatus status) {
		super(mensaje);
		this.errores = Map.of(campo, mensaje);
		this.status = status;
	}

	public Map<String, String> getErrores() {
		return errores;
	}

	public HttpStatus getStatus() {
		return status;
	}
}
