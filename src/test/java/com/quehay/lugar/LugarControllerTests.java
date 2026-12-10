package com.quehay.lugar;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;

class LugarControllerTests extends IntegracionTest {

	@Test
	void listaSoloLugaresConEventosPublicadosPorNombre() throws Exception {
		var teatro = lugar("Teatro Español");
		var bar = lugar("Bar La Estación");
		var soloPendiente = lugar("Lugar de propuesta rechazada");
		lugar("Lugar sin eventos");
		publicado("Obra", dia(1, 21), "teatro", teatro);
		publicado("Obra 2", dia(4, 21), "teatro", teatro);
		publicado("Obra vieja", dia(-4, 21), "teatro", teatro);
		publicado("Recital", dia(2, 21), "musica", bar);
		evento("Propuesta", dia(3, 21), "musica", soloPendiente, EstadoPublicacion.PENDIENTE);

		mvc.perform(get("/api/v1/lugares"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].nombre", contains("Bar La Estación", "Teatro Español")))
				.andExpect(jsonPath("$[0].slug").value("bar-la-estacion"))
				.andExpect(jsonPath("$[0].googleMapsUrl").value("https://maps.google.com/?q=bar-la-estacion"))
				.andExpect(jsonPath("$[0].cantidadProximosEventos").value(1))
				.andExpect(jsonPath("$[1].cantidadProximosEventos").value(2));
	}

	@Test
	void detalleIncluyeProximosEventosPublicados() throws Exception {
		var teatro = lugar("Teatro Español");
		publicado("Segunda obra", dia(5, 21), "teatro", teatro);
		publicado("Primera obra", dia(1, 21), "teatro", teatro);
		publicado("Obra pasada", dia(-5, 21), "teatro", teatro);
		evento("Obra pendiente", dia(2, 21), "teatro", teatro, EstadoPublicacion.PENDIENTE);

		mvc.perform(get("/api/v1/lugares/teatro-espanol"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Teatro Español"))
				.andExpect(jsonPath("$.direccion").value("Calle Falsa 123, Ayacucho"))
				.andExpect(jsonPath("$.cantidadProximosEventos").value(2))
				.andExpect(jsonPath("$.proximosEventos[*].titulo", contains("Primera obra", "Segunda obra")))
				.andExpect(jsonPath("$.proximosEventos[0].lugar.slug").value("teatro-espanol"));
	}

	@Test
	void lugarInexistenteOSinEventosPublicadosDa404() throws Exception {
		lugar("Lugar sin eventos");

		mvc.perform(get("/api/v1/lugares/lugar-sin-eventos"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("No existe el lugar 'lugar-sin-eventos'"));
		mvc.perform(get("/api/v1/lugares/no-existe"))
				.andExpect(status().isNotFound());
	}
}
