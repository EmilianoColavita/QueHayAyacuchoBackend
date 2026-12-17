package com.quehay.lugar;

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

class LugarAdminControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/admin/lugares";

	private String token;

	@BeforeEach
	void setUp() {
		token = bearerAdmin();
	}

	@Test
	void listaTodosLosLugaresAunqueNoTenganEventosPublicados() throws Exception {
		lugar("Plaza San Martín");
		Lugar conPendiente = lugar("Bar La Estación");
		evento("Propuesta", dia(2, 21), "musica", conPendiente, EstadoPublicacion.PENDIENTE);

		mvc.perform(conToken(get(URL)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].nombre").value(contains("Bar La Estación", "Plaza San Martín")))
				.andExpect(jsonPath("$[0].googlePlaceId").value("place-bar-la-estacion"));
		// en la API pública no aparece ninguno: no tienen eventos publicados
		mvc.perform(get("/api/v1/lugares")).andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void crearGeneraElSlugYNormalizaElInstagram() throws Exception {
		String json = """
				{ "nombre": "Centro Cultural Municipal", "descripcion": "Talleres", "direccion": "Moreno 1400",
				  "latitud": -37.15, "longitud": -58.48, "instagram": "https://instagram.com/CulturaAyacucho/",
				  "googlePlaceId": "abc123", "googleMapsUrl": "https://maps.google.com/?cid=1",
				  "imagenUrl": "http://localhost:8080/media/admin/lugar.webp" }
				""";

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.slug").value("centro-cultural-municipal"))
				.andExpect(jsonPath("$.instagram").value("culturaayacucho"))
				.andExpect(jsonPath("$.googlePlaceId").value("abc123"))
				.andExpect(jsonPath("$.imagenUrl").value("http://localhost:8080/media/admin/lugar.webp"));
	}

	@Test
	void crearConUnPlaceYaCargadoDa409() throws Exception {
		lugar("Teatro Español");

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"Teatro\", \"googlePlaceId\": \"place-teatro-espanol\" }"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.errores.googlePlaceId").value("Ese lugar de Google Maps ya está cargado como 'Teatro Español'"));
	}

	@Test
	void crearValidaLosDatos() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"\", \"latitud\": 120, \"googleMapsUrl\": \"http://x\" }"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"))
				.andExpect(jsonPath("$.errores.latitud").value("La latitud no es válida"))
				.andExpect(jsonPath("$.errores.googleMapsUrl").exists());
	}

	@Test
	void editarMantieneElSlugYPermiteConservarSuPropioPlace() throws Exception {
		Lugar l = lugar("Teatro Español");

		mvc.perform(conToken(put(URL + "/" + l.getId())).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"nombre\": \"Teatro Español de Ayacucho\", \"googlePlaceId\": \"place-teatro-espanol\" }"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Teatro Español de Ayacucho"))
				.andExpect(jsonPath("$.slug").value("teatro-espanol"))
				.andExpect(jsonPath("$.direccion").isEmpty());
	}

	@Test
	void borrarUnLugarSinEventos() throws Exception {
		Lugar l = lugar("Plaza San Martín");

		mvc.perform(conToken(delete(URL + "/" + l.getId()))).andExpect(status().isNoContent());

		assertThat(lugares.findById(l.getId())).isEmpty();
	}

	@Test
	void noSeBorraUnLugarConEventos() throws Exception {
		Lugar l = lugar("Plaza San Martín");
		evento("Feria", dia(2, 10), "ferias", l, EstadoPublicacion.RECHAZADO);

		mvc.perform(conToken(delete(URL + "/" + l.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.errores.lugar").exists());
	}

	@Test
	void lugarInexistenteDa404() throws Exception {
		mvc.perform(conToken(get(URL + "/999999"))).andExpect(status().isNotFound());
	}

	private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder request) {
		return request.header("Authorization", token);
	}
}
