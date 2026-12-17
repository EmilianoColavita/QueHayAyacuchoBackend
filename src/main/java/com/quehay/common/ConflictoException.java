package com.quehay.common;

import org.springframework.http.HttpStatus;

/**
 * La operación choca con el estado actual de los datos (p. ej. un Place de Google ya cargado o un lugar
 * con eventos que se quiere borrar). 409 con "errores": { campo: mensaje }.
 */
public class ConflictoException extends DatosInvalidosException {

	public ConflictoException(String campo, String mensaje) {
		super(campo, mensaje, HttpStatus.CONFLICT);
	}
}
