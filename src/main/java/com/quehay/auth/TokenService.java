package com.quehay.auth;

import java.time.Clock;
import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

/** Emite el JWT de un usuario: sub = email, claim "rol" = su rol, vence según app.jwt.duracion. */
@Service
@RequiredArgsConstructor
public class TokenService {

	public static final String CLAIM_ROL = "rol";

	private final JwtEncoder encoder;
	private final JwtProperties props;
	private final Clock clock;

	public String emitir(Usuario usuario) {
		Instant ahora = clock.instant();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(props.emisor())
				.subject(usuario.getEmail())
				.issuedAt(ahora)
				.expiresAt(ahora.plus(props.duracion()))
				.claim(CLAIM_ROL, usuario.getRol().name())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}
}
