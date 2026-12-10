package com.quehay.sitemap;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;

class SitemapControllerTests extends IntegracionTest {

	@Test
	void incluyeTodoLoPublicadoInclusoEventosPasados() throws Exception {
		var teatro = lugar("Teatro Español");
		lugar("Lugar sin eventos");
		publicado("Obra futura", dia(3, 21), "teatro", teatro);
		publicado("Obra pasada", dia(-30, 21), "teatro", teatro);
		evento("Propuesta", dia(2, 21), "musica", null, EstadoPublicacion.PENDIENTE);
		noticia("Noticia publicada", ahora().minusDays(1), EstadoPublicacion.PUBLICADO);
		noticia("Noticia programada", ahora().plusDays(1), EstadoPublicacion.PUBLICADO);
		noticia("Borrador", ahora().minusDays(1), EstadoPublicacion.PENDIENTE);

		mvc.perform(get("/api/v1/sitemap"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.eventos[*].slug", containsInAnyOrder("obra-futura", "obra-pasada")))
				.andExpect(jsonPath("$.eventos[0].actualizadoEn", endsWith("-03:00")))
				.andExpect(jsonPath("$.lugares[*].slug", containsInAnyOrder("teatro-espanol")))
				.andExpect(jsonPath("$.noticias[*].slug", containsInAnyOrder("noticia-publicada")));
	}
}
