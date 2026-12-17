package com.quehay.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.quehay.IntegracionTest;

class AuthControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/auth/login";

	@Autowired
	private LimiteLoginPorIp limite;

	@Autowired
	private JwtDecoder decoder;

	@BeforeEach
	void setUp() {
		limite.reiniciar();
		admin("admin@example.com");
	}

	@Test
	void loginCorrectoDevuelveUnTokenQueAbreElPanel() throws Exception {
		String cuerpo = login("  Admin@Example.com ", PASSWORD_ADMIN)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isString())
				.andReturn().getResponse().getContentAsString();
		String token = JsonPath.read(cuerpo, "$.token");

		var jwt = decoder.decode(token);
		assertThat(jwt.getSubject()).isEqualTo("admin@example.com");
		assertThat(jwt.getClaimAsString("rol")).isEqualTo("ADMIN");
		assertThat(jwt.getExpiresAt()).isAfter(jwt.getIssuedAt());

		mvc.perform(get("/api/v1/admin/lugares").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
	}

	@Test
	void contrasenaIncorrectaDa401SinDecirQueFallo() throws Exception {
		login("admin@example.com", "otra-contrasena-mala")
				.andExpect(status().isUnauthorized())
				.andExpect(header().string("Content-Type", containsString("application/problem+json")))
				.andExpect(jsonPath("$.detail").value("El email o la contraseña no son correctos"));
	}

	@Test
	void emailInexistenteDaElMismo401() throws Exception {
		login("nadie@example.com", PASSWORD_ADMIN)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("El email o la contraseña no son correctos"));
	}

	@Test
	void faltanDatosDa400ConErroresPorCampo() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.email").value("El email es obligatorio"))
				.andExpect(jsonPath("$.errores.password").value("La contraseña es obligatoria"));
	}

	@Test
	void despuesDeDemasiadosFallosResponde429AunConLaContrasenaCorrecta() throws Exception {
		for (int i = 0; i < 10; i++) {
			login("admin@example.com", "mala-" + i).andExpect(status().isUnauthorized());
		}
		login("admin@example.com", PASSWORD_ADMIN)
				.andExpect(status().isTooManyRequests())
				.andExpect(header().exists("Retry-After"));
	}

	private ResultActions login(String email, String password) throws Exception {
		return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password)));
	}
}
