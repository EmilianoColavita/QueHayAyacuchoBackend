package com.quehay.evento;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;

class EventoControllerTests extends IntegracionTest {

	@Test
	void listaSoloPublicadosQueNoTerminaronOrdenadosPorFecha() throws Exception {
		var teatro = lugar("Teatro Español");
		publicado("Segundo", dia(3, 21), "teatro", teatro);
		publicado("Primero", dia(1, 21), "musica", teatro);
		evento("Pendiente", dia(1, 20), "musica", teatro, EstadoPublicacion.PENDIENTE);
		evento("Rechazado", dia(2, 20), "musica", teatro, EstadoPublicacion.RECHAZADO);
		publicado("Ya paso", dia(-3, 21), "musica", teatro);

		mvc.perform(get("/api/v1/eventos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].titulo", contains("Primero", "Segundo")))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.content[0].slug").value("primero"))
				.andExpect(jsonPath("$.content[0].fechaInicio", endsWith("-03:00")))
				.andExpect(jsonPath("$.content[0].categoria.slug").value("musica"))
				.andExpect(jsonPath("$.content[0].categoria.nombre").value("Música"))
				.andExpect(jsonPath("$.content[0].categoria.icono").value("music"))
				.andExpect(jsonPath("$.content[0].lugar.slug").value("teatro-espanol"))
				.andExpect(jsonPath("$.content[0].lugar.nombre").value("Teatro Español"))
				.andExpect(jsonPath("$.content[0]", not(hasKey("contactoEmail"))))
				.andExpect(jsonPath("$.content[0]", not(hasKey("estado"))));
	}

	@Test
	void unEventoDeVariosDiasEnCursoSigueApareciendo() throws Exception {
		var feria = publicado("Feria de verano", dia(-1, 10), "ferias", null);
		feria.setFechaFin(dia(2, 20));

		mvc.perform(get("/api/v1/eventos"))
				.andExpect(jsonPath("$.content[*].titulo", contains("Feria de verano")))
				.andExpect(jsonPath("$.content[0].lugar").isEmpty());
	}

	@Test
	void filtraPorRangoDeDias() throws Exception {
		publicado("Dentro del rango", dia(5, 21), "musica", null);
		publicado("Antes del rango", dia(2, 21), "musica", null);
		publicado("Despues del rango", dia(8, 21), "musica", null);
		LocalDate hoy = LocalDate.now(Fechas.ZONA);

		mvc.perform(get("/api/v1/eventos")
						.param("desde", hoy.plusDays(4).toString())
						.param("hasta", hoy.plusDays(6).toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].titulo", contains("Dentro del rango")));
	}

	@Test
	void unEventoCortoQuePasaLaMedianocheCuentaSoloPorSuDiaDeInicio() throws Exception {
		var pena = publicado("Pena del jueves", dia(1, 21), "musica", null);
		pena.setFechaFin(dia(2, 1));
		var feria = publicado("Feria de tres dias", dia(1, 10), "ferias", null);
		feria.setFechaFin(dia(3, 20));
		LocalDate hoy = LocalDate.now(Fechas.ZONA);

		mvc.perform(get("/api/v1/eventos")
						.param("desde", hoy.plusDays(1).toString()).param("hasta", hoy.plusDays(1).toString()))
				.andExpect(jsonPath("$.content[*].titulo", contains("Feria de tres dias", "Pena del jueves")));
		mvc.perform(get("/api/v1/eventos")
						.param("desde", hoy.plusDays(2).toString()).param("hasta", hoy.plusDays(2).toString()))
				.andExpect(jsonPath("$.content[*].titulo", contains("Feria de tres dias")));
		mvc.perform(get("/api/v1/eventos").param("desde", hoy.plusDays(2).toString()))
				.andExpect(jsonPath("$.content[*].titulo", contains("Feria de tres dias")));
	}

	@Test
	void informaSiLaHoraEstaAConfirmar() throws Exception {
		var torneo = publicado("Torneo", dia(4, 0), "deportes", null);
		torneo.setHoraAConfirmar(true);
		torneo.setFechaFin(dia(4, 0).plusHours(23).plusMinutes(59));
		publicado("Con hora", dia(5, 20), "musica", null);

		mvc.perform(get("/api/v1/eventos"))
				.andExpect(jsonPath("$.content[0].horaAConfirmar").value(true))
				.andExpect(jsonPath("$.content[1].horaAConfirmar").value(false));
	}

	@Test
	void filtraPorCategoriaGratisYDestacado() throws Exception {
		var gratis = publicado("Taller gratis", dia(1, 18), "infantil", null);
		gratis.setGratis(true);
		gratis.setPrecio(null);
		var destacado = publicado("Show destacado", dia(2, 21), "musica", null);
		destacado.setDestacado(true);
		var vencido = publicado("Destacado vencido", dia(3, 21), "musica", null);
		vencido.setDestacado(true);
		vencido.setDestacadoHasta(ahora().minusDays(1));

		mvc.perform(get("/api/v1/eventos").param("categoria", "infantil"))
				.andExpect(jsonPath("$.content[*].titulo", contains("Taller gratis")));
		mvc.perform(get("/api/v1/eventos").param("gratis", "true"))
				.andExpect(jsonPath("$.content[*].titulo", contains("Taller gratis")));
		mvc.perform(get("/api/v1/eventos").param("destacado", "true"))
				.andExpect(jsonPath("$.content[*].titulo", contains("Show destacado")))
				.andExpect(jsonPath("$.content[0].destacado").value(true));
		mvc.perform(get("/api/v1/eventos").param("categoria", "musica"))
				.andExpect(jsonPath("$.content[1].titulo").value("Destacado vencido"))
				.andExpect(jsonPath("$.content[1].destacado").value(false));
	}

	@Test
	void buscaSinDistinguirTildesNiMayusculas() throws Exception {
		publicado("Peña Folklórica", dia(1, 21), "musica", null);
		var otro = publicado("Recital", dia(2, 21), "musica", null);
		otro.setDescripcion("Gran noche de MÚSICA en vivo");

		mvc.perform(get("/api/v1/eventos").param("q", "pena folk"))
				.andExpect(jsonPath("$.content[*].titulo", contains("Peña Folklórica")));
		mvc.perform(get("/api/v1/eventos").param("q", "musica"))
				.andExpect(jsonPath("$.content[*].titulo", contains("Recital")));
		mvc.perform(get("/api/v1/eventos").param("q", "100%"))
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void pagina() throws Exception {
		for (int i = 1; i <= 5; i++) {
			publicado("Evento " + i, dia(i, 20), "musica", null);
		}

		mvc.perform(get("/api/v1/eventos").param("page", "1").param("size", "2"))
				.andExpect(jsonPath("$.content[*].titulo", contains("Evento 3", "Evento 4")))
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(3));
	}

	@Test
	void parametrosInvalidosDevuelvenProblemDetail() throws Exception {
		mvc.perform(get("/api/v1/eventos").param("size", "500"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errores.size").value("size no puede ser mayor a 100"));
		mvc.perform(get("/api/v1/eventos").param("desde", "2026-12-20").param("hasta", "2026-12-10"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("La fecha 'hasta' no puede ser anterior a 'desde'"));
		mvc.perform(get("/api/v1/eventos").param("desde", "mañana"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Parámetro inválido"));
	}

	@Test
	void detalleDeEventoPublicado() throws Exception {
		var teatro = lugar("Teatro Español");
		var evento = publicado("Bernarda Alba", dia(2, 21), "teatro", teatro);
		evento.setDescripcion("Clásico de Lorca");
		evento.setLinkEntradas("https://entradas.example.com");
		evento.setOrganizador(organizador("Cultura Ayacucho", "culturaayacucho"));

		mvc.perform(get("/api/v1/eventos/bernarda-alba"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value("Bernarda Alba"))
				.andExpect(jsonPath("$.descripcion").value("Clásico de Lorca"))
				.andExpect(jsonPath("$.linkEntradas").value("https://entradas.example.com"))
				.andExpect(jsonPath("$.precio").value(1500.00))
				.andExpect(jsonPath("$.lugar.direccion").value("Calle Falsa 123, Ayacucho"))
				.andExpect(jsonPath("$.lugar.latitud").value(-37.15))
				.andExpect(jsonPath("$.lugar.googleMapsUrl").value("https://maps.google.com/?q=teatro-espanol"))
				.andExpect(jsonPath("$.organizador.nombre").value("Cultura Ayacucho"))
				.andExpect(jsonPath("$.organizador.instagram").value("culturaayacucho"))
				.andExpect(jsonPath("$.organizador", not(hasKey("email"))))
				.andExpect(jsonPath("$", not(hasKey("contactoEmail"))));
	}

	@Test
	void detalleDeEventoQueYaPasoSigueRespondiendo() throws Exception {
		publicado("Evento pasado", dia(-10, 21), "musica", null);

		mvc.perform(get("/api/v1/eventos/evento-pasado"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value("Evento pasado"));
	}

	@Test
	void detalleDeEventoNoPublicadoOInexistenteDa404() throws Exception {
		evento("Pendiente", dia(1, 20), "musica", null, EstadoPublicacion.PENDIENTE);

		mvc.perform(get("/api/v1/eventos/pendiente"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Recurso no encontrado"))
				.andExpect(jsonPath("$.detail").value("No existe el evento 'pendiente'"));
		mvc.perform(get("/api/v1/eventos/no-existe"))
				.andExpect(status().isNotFound());
	}
}
