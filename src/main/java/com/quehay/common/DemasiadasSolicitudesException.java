package com.quehay.common;

/** Límite de uso superado. Se traduce a 429 con el header Retry-After. */
public class DemasiadasSolicitudesException extends RuntimeException {

	private final long segundosDeEspera;

	public DemasiadasSolicitudesException(String mensaje, long segundosDeEspera) {
		super(mensaje);
		this.segundosDeEspera = Math.max(1, segundosDeEspera);
	}

	/** Segundos hasta que se puede volver a intentar (header Retry-After). */
	public long getSegundosDeEspera() {
		return segundosDeEspera;
	}
}
