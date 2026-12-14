package com.quehay.propuesta;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Límite de propuestas por IP con ventana deslizante, en memoria.
 *
 * Supuestos (documentados en el README):
 * - Hay una sola instancia del backend (VPS con Dokploy). Si se escala a varias, mover esto a la base o a Redis.
 * - El contador se pierde al reiniciar la app: es aceptable para frenar abuso, no es un registro.
 * - La IP que llega acá ya es la del cliente real: la resuelve Tomcat (RemoteIpValve) a partir de
 *   X-Forwarded-For, confiando solo en proxies internos (ver server.tomcat.remoteip en application.yaml).
 *
 * Solo cuentan las propuestas aceptadas: si una falla por validación se devuelve el cupo ({@link #devolver}).
 */
@Component
public class LimitePropuestasPorIp {

	/** Por encima de esta cantidad de IPs registradas se limpian las que ya no tienen envíos en la ventana. */
	private static final int UMBRAL_LIMPIEZA = 10_000;

	private final int limite;
	private final Duration ventana;
	private final Clock clock;
	private final Map<String, Deque<Instant>> envios = new ConcurrentHashMap<>();

	public LimitePropuestasPorIp(PropuestasProperties props, Clock clock) {
		this.limite = props.limitePorIp();
		this.ventana = props.ventana();
		this.clock = clock;
	}

	/**
	 * Registra un envío de la IP o lanza {@link LimitePropuestasExcedidoException} si ya llegó al límite.
	 *
	 * @return el instante registrado, para poder devolverlo si la propuesta no se acepta
	 */
	public Instant consumir(String ip) {
		Instant ahora = clock.instant();
		if (envios.size() > UMBRAL_LIMPIEZA) {
			limpiar(ahora);
		}
		// compute es atómico por clave: no hace falta sincronizar a mano
		envios.compute(ip, (k, deIp) -> {
			Deque<Instant> actual = deIp == null ? new ArrayDeque<>() : deIp;
			descartarViejos(actual, ahora);
			if (actual.size() >= limite) {
				Duration espera = Duration.between(ahora, actual.peekFirst().plus(ventana));
				throw new LimitePropuestasExcedidoException(limite, ventana, espera);
			}
			actual.addLast(ahora);
			return actual;
		});
		return ahora;
	}

	/** Devuelve el cupo de un envío que no terminó en una propuesta aceptada. */
	public void devolver(String ip, Instant registrado) {
		envios.computeIfPresent(ip, (k, deIp) -> {
			deIp.removeLastOccurrence(registrado);
			return deIp.isEmpty() ? null : deIp;
		});
	}

	/** Solo para tests. */
	public void reiniciar() {
		envios.clear();
	}

	private void limpiar(Instant ahora) {
		for (String ip : envios.keySet()) {
			envios.computeIfPresent(ip, (k, deIp) -> {
				descartarViejos(deIp, ahora);
				return deIp.isEmpty() ? null : deIp;
			});
		}
	}

	private void descartarViejos(Deque<Instant> deIp, Instant ahora) {
		Instant limiteVentana = ahora.minus(ventana);
		while (!deIp.isEmpty() && !deIp.peekFirst().isAfter(limiteVentana)) {
			deIp.pollFirst();
		}
	}
}
