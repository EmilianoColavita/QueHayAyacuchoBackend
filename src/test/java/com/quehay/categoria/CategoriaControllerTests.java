package com.quehay.categoria;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.quehay.IntegracionTest;

class CategoriaControllerTests extends IntegracionTest {

	@Test
	void listaLasCategoriasBase() throws Exception {
		mvc.perform(get("/api/v1/categorias"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].slug",
						contains("musica", "teatro", "ferias", "deportes", "gastronomia", "otros")))
				.andExpect(jsonPath("$[0].nombre").value("Música"))
				.andExpect(jsonPath("$[0].icono").value("music"))
				.andExpect(jsonPath("$[0].id").isNumber())
				.andExpect(jsonPath("$[5].nombre").value("Otros"))
				.andExpect(jsonPath("$[5].icono").value("sparkles"));
	}
}
