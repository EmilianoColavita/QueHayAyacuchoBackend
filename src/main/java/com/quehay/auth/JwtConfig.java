package com.quehay.auth;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Emisión y validación del JWT del admin: HS256 con la clave de {@link JwtProperties}. */
@Configuration
public class JwtConfig {

	private static final Logger log = LoggerFactory.getLogger(JwtConfig.class);
	static final String ALGORITMO = "HmacSHA256";

	@Bean
	SecretKey claveJwt(JwtProperties props, Environment entorno) {
		byte[] bytes;
		if (props.secreto() != null) {
			bytes = props.secreto().getBytes(StandardCharsets.UTF_8);
		} else if (entorno.acceptsProfiles(Profiles.of("prod"))) {
			throw new IllegalStateException("Falta configurar JWT_SECRET (al menos 32 caracteres)");
		} else {
			// Solo dev y tests
			log.warn("No se configuró JWT_SECRET: se usa una clave al azar. Los tokens dejan de valer al reiniciar.");
			bytes = new byte[32];
			new SecureRandom().nextBytes(bytes);
		}
		return new SecretKeySpec(bytes, ALGORITMO);
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey claveJwt) {
		return NimbusJwtEncoder.withSecretKey(claveJwt).build();
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey claveJwt, JwtProperties props) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(claveJwt).macAlgorithm(MacAlgorithm.HS256).build();
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				new JwtTimestampValidator(), new JwtIssuerValidator(props.emisor())));
		return decoder;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
