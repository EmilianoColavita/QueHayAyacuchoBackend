package com.quehay.noticia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

class NoticiaAdminControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/admin/noticias";

	private String token;

	@BeforeEach
	void setUp() {
		token = bearerAdmin();
	}

	@Test
	void listaTodasIncluidasLasPendientesYProgramadas() throws Exception {
		noticia("Publicada", ahora().minusDays(1), EstadoPublicacion.PUBLICADO);
		noticia("Borrador", null, EstadoPublicacion.PENDIENTE);
		noticia("Programada", ahora().plusDays(3), EstadoPublicacion.PUBLICADO);

		mvc.perform(conToken(get(URL)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].titulo", contains("Programada", "Borrador", "Publicada")))
				.andExpect(jsonPath("$.content[0].visible").value(false))
				.andExpect(jsonPath("$.content[2].visible").value(true))
				.andExpect(jsonPath("$.content[2].contenido").value("Contenido de Publicada"))
				.andExpect(jsonPath("$.totalElements").value(3));
		mvc.perform(conToken(get(URL).param("estado", "PENDIENTE")))
				.andExpect(jsonPath("$.content[*].titulo", contains("Borrador")));
	}

	@Test
	void crearSinEstadoLaPublicaAhora() throws Exception {
		String json = """
				{ "titulo": "Vuelve la Fiesta del Ternero", "resumen": "Fechas confirmadas",
				  "contenido": "Texto largo", "imagenUrl": "http://localhost:8080/media/admin/ternero.webp" }
				""";

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.slug").value("vuelve-la-fiesta-del-ternero"))
				.andExpect(jsonPath("$.estado").value("PUBLICADO"))
				.andExpect(jsonPath("$.publicadaEn").isNotEmpty())
				.andExpect(jsonPath("$.visible").value(true));

		mvc.perform(get("/api/v1/noticias/vuelve-la-fiesta-del-ternero"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contenido").value("Texto largo"));
	}

	@Test
	void unaNoticiaConFechaFuturaQuedaProgramada() throws Exception {
		String json = """
				{ "titulo": "Programada", "publicadaEn": "%s" }
				""".formatted(ahora().plusDays(2));

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.estado").value("PUBLICADO"))
				.andExpect(jsonPath("$.visible").value(false));

		mvc.perform(get("/api/v1/noticias/programada")).andExpect(status().isNotFound());
	}

	@Test
	void crearValidaLosDatos() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"titulo\": \"\", \"imagenUrl\": \"https://otro-sitio.com/foto.jpg\" }"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.titulo").value("El título es obligatorio"));
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"titulo\": \"Nota\", \"imagenUrl\": \"https://otro-sitio.com/foto.jpg\" }"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.imagenUrl").value("La imagen tiene que subirse con POST /admin/media"));
	}

	@Test
	void editarMantieneElSlugYConEstadoNullLoConserva() throws Exception {
		Noticia n = noticia("Borrador", null, EstadoPublicacion.PENDIENTE);

		mvc.perform(conToken(put(URL + "/" + n.getId())).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"titulo\": \"Nota corregida\", \"resumen\": \"Nuevo resumen\" }"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value("Nota corregida"))
				.andExpect(jsonPath("$.slug").value("borrador"))
				.andExpect(jsonPath("$.estado").value("PENDIENTE"))
				.andExpect(jsonPath("$.contenido").isEmpty())
				.andExpect(jsonPath("$.publicadaEn").isEmpty());
	}

	@Test
	void publicarYOcultarConPatch() throws Exception {
		Noticia n = noticia("Borrador", null, EstadoPublicacion.PENDIENTE);

		mvc.perform(conToken(patch(URL + "/" + n.getId() + "/estado")).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"estado\": \"PUBLICADO\" }"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.publicadaEn").isNotEmpty())
				.andExpect(jsonPath("$.visible").value(true));
		mvc.perform(get("/api/v1/noticias/borrador")).andExpect(status().isOk());

		mvc.perform(conToken(patch(URL + "/" + n.getId() + "/estado")).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"estado\": \"PENDIENTE\" }"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.visible").value(false));
		mvc.perform(get("/api/v1/noticias/borrador")).andExpect(status().isNotFound());

		mvc.perform(conToken(patch(URL + "/" + n.getId() + "/estado")).contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.estado").value("El estado es obligatorio"));
	}

	@Test
	void borrarUnaNoticia() throws Exception {
		Noticia n = noticia("Vieja", ahora().minusDays(30), EstadoPublicacion.PUBLICADO);

		mvc.perform(conToken(delete(URL + "/" + n.getId()))).andExpect(status().isNoContent());

		assertThat(noticias.findById(n.getId())).isEmpty();
	}

	@Test
	void noticiaInexistenteDa404() throws Exception {
		mvc.perform(conToken(get(URL + "/999999"))).andExpect(status().isNotFound());
		mvc.perform(conToken(delete(URL + "/999999"))).andExpect(status().isNotFound());
	}

	private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder request) {
		return request.header("Authorization", token);
	}
}
