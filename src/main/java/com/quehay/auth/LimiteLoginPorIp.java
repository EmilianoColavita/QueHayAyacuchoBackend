package com.quehay.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.quehay.common.DemasiadasSolicitudesException;

/**
 * Intentos de login fallidos por IP, con ventana deslizante y en memoria (mismos supuestos que el
 * límite de propuestas: una sola instancia; la IP la resuelve Tomcat desde X-Forwarded-For).
 * Al llegar al límite, la IP no puede volver a intentar (ni con la contraseña correcta) hasta que
 * venza el fallo más viejo. Un login correcto borra los fallos de esa IP.
 */
@Component
public class LimiteLoginPorIp {

	private static final int UMBRAL_LIMPIEZA = 10_000;

	private final int limite;
	private final Duration ventana;
	private final Clock clock;
	private final Map<String, Deque<Instant>> fallos = new ConcurrentHashMap<>();

	public LimiteLoginPorIp(LoginProperties props, Clock clock) {
		this.limite = props.intentosPorIp();
		this.ventana = props.ventana();
		this.clock = clock;
	}

	/** Lanza 429 si la IP ya agotó sus intentos. */
	public void verificar(String ip) {
		Instant ahora = clock.instant();
		fallos.computeIfPresent(ip, (k, deIp) -> {
			descartarViejos(deIp, ahora);
			if (deIp.size() >= limite) {
				long segundos = Duration.between(ahora, deIp.peekFirst().plus(ventana)).toSeconds() + 1;
				throw new DemasiadasSolicitudesException(
						"Hubo demasiados intentos fallidos. Esperá unos minutos y volvé a intentar.", segundos);
			}
			return deIp.isEmpty() ? null : deIp;
		});
	}

	public void registrarFallo(String ip) {
		Instant ahora = clock.instant();
		if (fallos.size() > UMBRAL_LIMPIEZA) {
			limpiar(ahora);
		}
		fallos.compute(ip, (k, deIp) -> {
			Deque<Instant> actual = deIp == null ? new ArrayDeque<>() : deIp;
			descartarViejos(actual, ahora);
			actual.addLast(ahora);
			return actual;
		});
	}

	public void registrarExito(String ip) {
		fallos.remove(ip);
	}

	/** Solo para tests. */
	public void reiniciar() {
		fallos.clear();
	}

	private void limpiar(Instant ahora) {
		for (String ip : fallos.keySet()) {
			fallos.computeIfPresent(ip, (k, deIp) -> {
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
