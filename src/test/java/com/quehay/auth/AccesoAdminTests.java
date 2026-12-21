package com.quehay.auth;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.RequestBuilder;

import com.quehay.IntegracionTest;

/** Las rutas /admin exigen un JWT válido con rol ADMIN; las públicas no cambian. */
class AccesoAdminTests extends IntegracionTest {

	@Autowired
	private JwtEncoder encoder;

	@Autowired
	private JwtProperties props;

	static Stream<RequestBuilder> rutasAdmin() {
		String json = "{}";
		return Stream.of(
				get("/api/v1/admin/eventos"),
				get("/api/v1/admin/eventos?estado=PENDIENTE"),
				get("/api/v1/admin/eventos/1"),
				post("/api/v1/admin/eventos").contentType(MediaType.APPLICATION_JSON).content(json),
				put("/api/v1/admin/eventos/1").contentType(MediaType.APPLICATION_JSON).content(json),
				patch("/api/v1/admin/eventos/1/estado").contentType(MediaType.APPLICATION_JSON)
						.content("{\"estado\":\"PUBLICADO\"}"),
				patch("/api/v1/admin/eventos/1/destacado").contentType(MediaType.APPLICATION_JSON)
						.content("{\"destacado\":true}"),
				delete("/api/v1/admin/eventos/1"),
				get("/api/v1/admin/lugares"),
				post("/api/v1/admin/lugares").contentType(MediaType.APPLICATION_JSON).content(json),
				put("/api/v1/admin/lugares/1").contentType(MediaType.APPLICATION_JSON).content(json),
				delete("/api/v1/admin/lugares/1"),
				get("/api/v1/admin/noticias"),
				get("/api/v1/admin/noticias/1"),
				post("/api/v1/admin/noticias").contentType(MediaType.APPLICATION_JSON).content(json),
				put("/api/v1/admin/noticias/1").contentType(MediaType.APPLICATION_JSON).content(json),
				patch("/api/v1/admin/noticias/1/estado").contentType(MediaType.APPLICATION_JSON)
						.content("{\"estado\":\"PUBLICADO\"}"),
				delete("/api/v1/admin/noticias/1"),
				get("/api/v1/admin/categorias"),
				get("/api/v1/admin/categorias/1"),
				post("/api/v1/admin/categorias").contentType(MediaType.APPLICATION_JSON).content(json),
				put("/api/v1/admin/categorias/1").contentType(MediaType.APPLICATION_JSON).content(json),
				delete("/api/v1/admin/categorias/1"),
				multipart("/api/v1/admin/media"),
				get("/api/v1/admin/no-existe"));
	}

	@ParameterizedTest
	@MethodSource("rutasAdmin")
	void sinTokenDa401ConProblemDetail(RequestBuilder request) throws Exception {
		mvc.perform(request)
				.andExpect(status().isUnauthorized())
				.andExpect(header().string("WWW-Authenticate", "Bearer"))
				.andExpect(header().string("Content-Type", containsString("application/problem+json")))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.title").value("No autenticado"));
	}

	@Test
	void tokenMalFormadoDa401() throws Exception {
		mvc.perform(get("/api/v1/admin/eventos").header("Authorization", "Bearer esto-no-es-un-jwt"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("No autenticado"));
	}

	@Test
	void tokenVencidoDa401() throws Exception {
		Instant hace2Horas = Instant.now().minus(2, ChronoUnit.HOURS);
		String token = firmar(encoder, claims("ADMIN", props.emisor()).issuedAt(hace2Horas.minus(8, ChronoUnit.HOURS))
				.expiresAt(hace2Horas).build());

		mvc.perform(get("/api/v1/admin/eventos").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void tokenFirmadoConOtraClaveDa401() throws Exception {
		var otraClave = new SecretKeySpec("otra-clave-que-no-es-la-del-servidor-1234".getBytes(StandardCharsets.UTF_8),
				"HmacSHA256");
		String token = firmar(NimbusJwtEncoder.withSecretKey(otraClave).build(), claims("ADMIN", props.emisor()).build());

		mvc.perform(get("/api/v1/admin/eventos").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void tokenDeOtroEmisorDa401() throws Exception {
		String token = firmar(encoder, claims("ADMIN", "otro-sistema").build());

		mvc.perform(get("/api/v1/admin/eventos").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@ParameterizedTest
	@MethodSource("rutasAdmin")
	void tokenValidoSinRolAdminDa403(RequestBuilder request) throws Exception {
		String token = firmar(encoder, claims("EDITOR", props.emisor()).build());

		mvc.perform(conHeader(request, "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(header().string("Content-Type", containsString("application/problem+json")))
				.andExpect(jsonPath("$.title").value("Acceso denegado"));
	}

	private static RequestBuilder conHeader(RequestBuilder request, String authorization) {
		return servletContext -> {
			var r = request.buildRequest(servletContext);
			r.addHeader("Authorization", authorization);
			return r;
		};
	}

	@Test
	void tokenDeAdminDa200() throws Exception {
		mvc.perform(get("/api/v1/admin/eventos").header("Authorization", bearerAdmin()))
				.andExpect(status().isOk());
	}

	@Test
	void lasRutasPublicasIgnoranUnTokenInvalido() throws Exception {
		mvc.perform(get("/api/v1/categorias").header("Authorization", "Bearer token-viejo-o-roto"))
				.andExpect(status().isOk());
		mvc.perform(get("/api/v1/eventos")).andExpect(status().isOk());
	}

	private static JwtClaimsSet.Builder claims(String rol, String emisor) {
		Instant ahora = Instant.now();
		return JwtClaimsSet.builder()
				.issuer(emisor)
				.subject("alguien@example.com")
				.issuedAt(ahora)
				.expiresAt(ahora.plus(1, ChronoUnit.HOURS))
				.claim(TokenService.CLAIM_ROL, rol);
	}

	private static String firmar(JwtEncoder encoder, JwtClaimsSet claims) {
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}
}
