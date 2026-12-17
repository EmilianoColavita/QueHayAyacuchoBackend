package com.quehay.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del JWT del admin.
 *
 * @param secreto  clave HMAC (HS256) de al menos 32 bytes. Env: JWT_SECRET. Obligatoria en prod; en dev y
 *                 tests, si falta, se genera una al azar en cada arranque (los tokens no sobreviven un reinicio)
 * @param duracion validez del token. Env: JWT_DURACION (default 8h)
 * @param emisor   claim "iss" de los tokens emitidos y exigido al validarlos
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secreto, Duration duracion, String emisor) {

	static final int LARGO_MINIMO_SECRETO = 32;

	public JwtProperties {
		secreto = secreto == null || secreto.isBlank() ? null : secreto;
		if (secreto != null && secreto.getBytes(StandardCharsets.UTF_8).length < LARGO_MINIMO_SECRETO) {
			throw new IllegalArgumentException(
					"app.jwt.secreto (JWT_SECRET) tiene que tener al menos %d caracteres".formatted(LARGO_MINIMO_SECRETO));
		}
		duracion = duracion == null ? Duration.ofHours(8) : duracion;
		if (duracion.isNegative() || duracion.isZero()) {
			throw new IllegalArgumentException("app.jwt.duracion tiene que ser positiva");
		}
		emisor = emisor == null || emisor.isBlank() ? "que-hay-ayacucho" : emisor;
	}
}
