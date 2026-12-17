package com.quehay.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Freno a la fuerza bruta del login: intentos fallidos admitidos por IP en la ventana.
 * Default: 10 cada 15 minutos. Env: LOGIN_INTENTOS_POR_IP, LOGIN_VENTANA.
 */
@ConfigurationProperties(prefix = "app.login")
public record LoginProperties(Integer intentosPorIp, Duration ventana) {

	public LoginProperties {
		intentosPorIp = intentosPorIp == null ? 10 : intentosPorIp;
		ventana = ventana == null ? Duration.ofMinutes(15) : ventana;
		if (intentosPorIp < 1) {
			throw new IllegalArgumentException("app.login.intentos-por-ip tiene que ser al menos 1");
		}
		if (ventana.isNegative() || ventana.isZero()) {
			throw new IllegalArgumentException("app.login.ventana tiene que ser positiva");
		}
	}
}
