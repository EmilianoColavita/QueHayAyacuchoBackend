package com.quehay.noticia;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;

class NoticiaControllerTests extends IntegracionTest {

	@Test
	void listaPublicadasDeLaMasNuevaALaMasVieja() throws Exception {
		noticia("Vieja", ahora().minusDays(10), EstadoPublicacion.PUBLICADO);
		noticia("Nueva", ahora().minusHours(2), EstadoPublicacion.PUBLICADO);
		noticia("Borrador", ahora().minusDays(1), EstadoPublicacion.PENDIENTE);
		noticia("Programada", ahora().plusDays(2), EstadoPublicacion.PUBLICADO);

		mvc.perform(get("/api/v1/noticias"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].titulo", contains("Nueva", "Vieja")))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.content[0].resumen").value("Resumen de Nueva"))
				.andExpect(jsonPath("$.content[0].publicadaEn", endsWith("-03:00")));
	}

	@Test
	void detalleIncluyeContenido() throws Exception {
		noticia("Abrió la inscripción", ahora().minusDays(1), EstadoPublicacion.PUBLICADO);

		mvc.perform(get("/api/v1/noticias/abrio-la-inscripcion"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contenido").value("Contenido de Abrió la inscripción"));
	}

	@Test
	void noticiaNoPublicadaDa404() throws Exception {
		noticia("Borrador", ahora().minusDays(1), EstadoPublicacion.PENDIENTE);

		mvc.perform(get("/api/v1/noticias/borrador"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Recurso no encontrado"));
	}
}
