package com.quehay.categoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;

class CategoriaAdminControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/admin/categorias";

	private String token;

	@BeforeEach
	void setUp() {
		token = bearerAdmin();
	}

	@Test
	void listaEnElOrdenPublicoConLaCantidadDeEventos() throws Exception {
		evento("Propuesta", dia(2, 21), "musica", null, EstadoPublicacion.PENDIENTE);
		publicado("Recital", dia(3, 21), "musica", null);

		mvc.perform(conToken(get(URL)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].slug",
						contains("musica", "teatro", "ferias", "deportes", "gastronomia", "otros")))
				.andExpect(jsonPath("$[0].cantidadEventos").value(2))
				.andExpect(jsonPath("$[1].cantidadEventos").value(0));
	}

	@Test
	void crearGeneraElSlugYQuedaAlFinalDelListadoPublico() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"  Cine y Fotografía \", \"icono\": \"clapperboard\" }"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.slug").value("cine-y-fotografia"))
				.andExpect(jsonPath("$.nombre").value("Cine y Fotografía"))
				.andExpect(jsonPath("$.icono").value("clapperboard"))
				.andExpect(jsonPath("$.cantidadEventos").value(0));

		mvc.perform(get("/api/v1/categorias"))
				.andExpect(jsonPath("$[6].slug").value("cine-y-fotografia"));
	}

	@Test
	void noSePuedeRepetirElNombre() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"MUSICA\" }"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.errores.nombre").value("Ya existe la categoría 'Música'"));
	}

	@Test
	void crearValidaLosDatos() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"\", \"icono\": \"Icono Raro\" }"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"))
				.andExpect(jsonPath("$.errores.icono").exists());
	}

	@Test
	void editarMantieneElSlug() throws Exception {
		Long id = categorias.findBySlug("teatro").orElseThrow().getId();

		mvc.perform(conToken(put(URL + "/" + id)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"Teatro y danza\", \"icono\": \"drama\" }"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Teatro y danza"))
				.andExpect(jsonPath("$.slug").value("teatro"));

		// se puede guardar con su propio nombre (no choca consigo misma)
		mvc.perform(conToken(put(URL + "/" + id)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"Teatro\" }"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.icono").isEmpty());
	}

	@Test
	void borrarUnaCategoriaSinEventos() throws Exception {
		Long id = categorias.findBySlug("teatro").orElseThrow().getId();

		mvc.perform(conToken(delete(URL + "/" + id))).andExpect(status().isNoContent());

		assertThat(categorias.findById(id)).isEmpty();
	}

	@Test
	void noSeBorraUnaCategoriaConEventos() throws Exception {
		evento("Feria", dia(2, 10), "ferias", null, EstadoPublicacion.RECHAZADO);
		Long id = categorias.findBySlug("ferias").orElseThrow().getId();

		mvc.perform(conToken(delete(URL + "/" + id)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.errores.categoria").exists());
	}

	@Test
	void categoriaInexistenteDa404() throws Exception {
		mvc.perform(conToken(get(URL + "/999999"))).andExpect(status().isNotFound());
	}

	private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder request) {
		return request.header("Authorization", token);
	}
}
