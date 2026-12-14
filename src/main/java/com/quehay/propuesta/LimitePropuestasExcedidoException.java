package com.quehay.propuesta;

import java.time.Duration;

import com.quehay.common.DemasiadasSolicitudesException;

/** Se superó el límite de propuestas por IP. Se traduce a 429 con Retry-After. */
public class LimitePropuestasExcedidoException extends DemasiadasSolicitudesException {

	public LimitePropuestasExcedidoException(int limite, Duration ventana, Duration espera) {
		super("Llegaste al límite de %d propuestas %s. Probá de nuevo en %s."
				.formatted(limite, ventana.equals(Duration.ofHours(1)) ? "por hora" : "cada " + describir(ventana),
						describir(espera)),
				(Math.max(0, espera.toMillis()) + 999) / 1000);
	}

	static String describir(Duration d) {
		long minutos = Math.max(1, (d.toSeconds() + 59) / 60);
		long horas = minutos / 60;
		long resto = minutos % 60;
		String textoHoras = horas == 1 ? "1 hora" : horas + " horas";
		String textoMinutos = resto == 1 ? "1 minuto" : resto + " minutos";
		if (horas == 0) {
			return textoMinutos;
		}
		return resto == 0 ? textoHoras : textoHoras + " y " + textoMinutos;
	}
}
