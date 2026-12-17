package com.quehay.auth;

/** Email o contraseña incorrectos. Se traduce a 401 (sin decir cuál de los dos falló). */
public class CredencialesInvalidasException extends RuntimeException {

	public CredencialesInvalidasException() {
		super("El email o la contraseña no son correctos");
	}
}
