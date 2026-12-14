package com.quehay.propuesta;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Límite de propuestas públicas por IP (RN-QH-012). Default: 5 por hora.
 * Env: PROPUESTAS_LIMITE_POR_IP, PROPUESTAS_VENTANA (p. ej. 1h, 30m).
 */
@ConfigurationProperties(prefix = "app.propuestas")
public record PropuestasProperties(Integer limitePorIp, Duration ventana) {

	public PropuestasProperties {
		limitePorIp = limitePorIp == null ? 5 : limitePorIp;
		ventana = ventana == null ? Duration.ofHours(1) : ventana;
		if (limitePorIp < 1) {
			throw new IllegalArgumentException("app.propuestas.limite-por-ip tiene que ser al menos 1");
		}
		if (ventana.isNegative() || ventana.isZero()) {
			throw new IllegalArgumentException("app.propuestas.ventana tiene que ser positiva");
		}
	}
}
