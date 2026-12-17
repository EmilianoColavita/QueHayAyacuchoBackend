package com.quehay.media;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.jayway.jsonpath.JsonPath;
import com.quehay.IntegracionTest;

class MediaAdminControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/admin/media";
	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3, 4 };

	@Test
	void subeLaImagenYDevuelveSuUrlPublica() throws Exception {
		String cuerpo = mvc.perform(multipart(URL).file(new MockMultipartFile("imagen", "foto.png", "image/png", PNG))
						.header("Authorization", bearerAdmin()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.url", matchesPattern("^http://localhost:8080/media/admin/[0-9a-f-]{36}\\.png$")))
				.andReturn().getResponse().getContentAsString();

		String url = JsonPath.read(cuerpo, "$.url");
		mvc.perform(get(url.replace("http://localhost:8080", "")))
				.andExpect(status().isOk())
				.andExpect(content().bytes(PNG));
	}

	@Test
	void rechazaLoQueNoEsUnaImagen() throws Exception {
		mvc.perform(multipart(URL)
						.file(new MockMultipartFile("imagen", "foto.png", "image/png",
								"no soy una imagen".getBytes(StandardCharsets.UTF_8)))
						.header("Authorization", bearerAdmin()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.imagen").value("La imagen tiene que ser JPG, PNG o WebP"));
	}

	@Test
	void sinImagenDa400() throws Exception {
		mvc.perform(multipart(URL).header("Authorization", bearerAdmin()))
				.andExpect(status().isBadRequest());
	}
}
