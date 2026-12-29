package com.quehay.evento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.lugar.Lugar;

class EventoAdminControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/admin/eventos";

	private String token;

	@BeforeEach
	void setUp() {
		token = bearerAdmin();
	}

	// ---------- moderación ----------

	@Test
	void laColaDePendientesVieneDelMasViejoAlMasNuevoConDatosDeContacto() throws Exception {
		Evento primero = evento("Propuesta uno", dia(5, 21), "musica", null, EstadoPublicacion.PENDIENTE);
		Evento segundo = evento("Propuesta dos", dia(1, 21), "musica", null, EstadoPublicacion.PENDIENTE);
		publicado("Ya publicado", dia(2, 21), "musica", null);
		eventos.flush();

		mvc.perform(conToken(get(URL).param("estado", "PENDIENTE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content[*].id").value(contains(
						primero.getId().intValue(), segundo.getId().intValue())))
				.andExpect(jsonPath("$.content[0].estado").value("PENDIENTE"))
				.andExpect(jsonPath("$.content[0].origen").value("ADMIN"))
				.andExpect(jsonPath("$.content[0].contactoEmail").value("contacto-privado@example.com"));
	}

	@Test
	void sinEstadoListaTodosIncluidosLosPasados() throws Exception {
		evento("Pendiente", dia(3, 21), "musica", null, EstadoPublicacion.PENDIENTE);
		evento("Rechazado", dia(4, 21), "musica", null, EstadoPublicacion.RECHAZADO);
		publicado("Pasado", dia(-10, 21), "musica", null);

		mvc.perform(conToken(get(URL)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.content[*].titulo").value(contains("Rechazado", "Pendiente", "Pasado")));
	}

	@Test
	void estadoInvalidoDa400() throws Exception {
		mvc.perform(conToken(get(URL).param("estado", "BORRADOR"))).andExpect(status().isBadRequest());
	}

	@Test
	void aprobarUnaPropuestaLaPublicaEnElSitio() throws Exception {
		Evento e = evento("Peña del club", dia(3, 21), "musica", null, EstadoPublicacion.PENDIENTE);
		mvc.perform(get("/api/v1/eventos/" + e.getSlug())).andExpect(status().isNotFound());

		mvc.perform(conToken(patch(URL + "/" + e.getId() + "/estado"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"PUBLICADO\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("PUBLICADO"));

		mvc.perform(get("/api/v1/eventos/" + e.getSlug())).andExpect(status().isOk());
		mvc.perform(get("/api/v1/eventos")).andExpect(jsonPath("$.content[*].slug").value(contains(e.getSlug())));
	}

	@Test
	void rechazarUnEventoLoSacaDelSitio() throws Exception {
		Evento e = publicado("Show cancelado", dia(3, 21), "musica", null);

		mvc.perform(conToken(patch(URL + "/" + e.getId() + "/estado"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"RECHAZADO\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("RECHAZADO"));

		mvc.perform(get("/api/v1/eventos/" + e.getSlug())).andExpect(status().isNotFound());
	}

	@Test
	void cambiarEstadoSinEstadoDa400() throws Exception {
		Evento e = evento("Algo", dia(3, 21), "musica", null, EstadoPublicacion.PENDIENTE);

		mvc.perform(conToken(patch(URL + "/" + e.getId() + "/estado"))
						.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.estado").value("El estado es obligatorio"));
	}

	@Test
	void eventoInexistenteDa404() throws Exception {
		mvc.perform(conToken(get(URL + "/999999"))).andExpect(status().isNotFound());
		mvc.perform(conToken(patch(URL + "/999999/estado"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"PUBLICADO\"}"))
				.andExpect(status().isNotFound());
		mvc.perform(conToken(delete(URL + "/999999"))).andExpect(status().isNotFound());
	}

	// ---------- alta y edición ----------

	@Test
	void crearSinEstadoNacePublicadoConOrigenAdmin() throws Exception {
		Lugar teatro = lugar("Teatro Español");
		String json = """
				{ "titulo": "Obra de teatro", "descripcion": "Comedia", "fechaInicio": "%s", "fechaFin": "%s",
				  "precio": 3000, "gratis": false, "linkEntradas": "https://entradas.example.com/obra",
				  "imagenUrl": "http://localhost:8080/media/admin/foto.jpg",
				  "categoria": "teatro", "lugarId": %d,
				  "organizador": { "nombre": "Grupo de Teatro", "instagram": "@GrupoTeatro" } }
				""".formatted(dia(4, 21), dia(4, 23), teatro.getId());

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.slug").value("obra-de-teatro"))
				.andExpect(jsonPath("$.estado").value("PUBLICADO"))
				.andExpect(jsonPath("$.origen").value("ADMIN"))
				.andExpect(jsonPath("$.categoria.slug").value("teatro"))
				.andExpect(jsonPath("$.lugar.id").value(teatro.getId()))
				.andExpect(jsonPath("$.organizador.instagram").value("grupoteatro"))
				.andExpect(jsonPath("$.precio").value(3000))
				.andExpect(jsonPath("$.imagenUrl").value("http://localhost:8080/media/admin/foto.jpg"))
				.andExpect(jsonPath("$.creadoEn").isNotEmpty());

		mvc.perform(get("/api/v1/eventos/obra-de-teatro"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lugar.slug").value("teatro-espanol"));
	}

	@Test
	void crearPendienteNoLoPublica() throws Exception {
		String json = """
				{ "titulo": "Borrador", "fechaInicio": "%s", "categoria": "musica", "estado": "PENDIENTE" }
				""".formatted(dia(4, 21));

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.estado").value("PENDIENTE"));
		mvc.perform(get("/api/v1/eventos/borrador")).andExpect(status().isNotFound());
	}

	@Test
	void crearConHoraAConfirmarGuardaElDiaCompletoYDescartaElPrecioSiEsGratis() throws Exception {
		String json = """
				{ "titulo": "Feria", "fechaInicio": "%s", "fechaFin": "%s", "horaAConfirmar": true,
				  "gratis": true, "precio": 500, "categoria": "ferias" }
				""".formatted(dia(6, 15), dia(9, 15));

		String cuerpo = mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.horaAConfirmar").value(true))
				.andExpect(jsonPath("$.gratis").value(true))
				.andExpect(jsonPath("$.precio").isEmpty())
				.andReturn().getResponse().getContentAsString();

		Evento e = eventos.findById(((Number) JsonPath.read(cuerpo, "$.id")).longValue()).orElseThrow();
		var inicio = e.getFechaInicio().atZoneSameInstant(Fechas.ZONA);
		var fin = e.getFechaFin().atZoneSameInstant(Fechas.ZONA);
		assertThat(inicio.toLocalTime()).isEqualTo(LocalTime.MIDNIGHT);
		assertThat(fin.toLocalTime()).isEqualTo(LocalTime.of(23, 59));
		assertThat(inicio.toLocalDate()).isEqualTo(dia(6, 15).toLocalDate()).isEqualTo(fin.toLocalDate());
	}

	@Test
	void crearValidaLosDatos() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.titulo").value("El título es obligatorio"))
				.andExpect(jsonPath("$.errores.fechaInicio").value("La fecha de inicio es obligatoria"))
				.andExpect(jsonPath("$.errores.categoria").value("La categoría es obligatoria"));

		crear("""
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "opera" }""".formatted(dia(1, 20)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.categoria").value("La categoría 'opera' no existe"));

		crear("""
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "musica", "lugarId": 999999 }""".formatted(dia(1, 20)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.lugarId").value("No existe el lugar 999999"));

		crear("""
				{ "titulo": "X", "fechaInicio": "%s", "fechaFin": "%s", "categoria": "musica" }"""
				.formatted(dia(2, 20), dia(1, 20)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.fechaFin").value("La fecha de fin no puede ser anterior a la de inicio"));

		crear("""
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "musica",
				  "imagenUrl": "https://otro-sitio.example.com/foto.jpg" }""".formatted(dia(1, 20)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.imagenUrl").value("La imagen tiene que subirse con POST /admin/media"));

		crear("""
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "musica",
				  "organizador": { "nombre": "Org", "instagram": "no es un usuario!" } }""".formatted(dia(1, 20)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores['organizador.instagram']").exists());

		assertThat(eventos.count()).isZero();
	}

	@Test
	void editarReemplazaLosDatosPeroNoElSlugNiElEstadoNiElDestacado() throws Exception {
		Evento e = publicado("Recital", dia(3, 21), "musica", lugar("Bar La Estación"));
		e.setDestacado(true);
		String json = """
				{ "titulo": "Recital acústico", "fechaInicio": "%s", "categoria": "teatro", "lugarId": null }
				""".formatted(dia(5, 22));

		mvc.perform(conToken(put(URL + "/" + e.getId())).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value("Recital acústico"))
				.andExpect(jsonPath("$.slug").value("recital"))
				.andExpect(jsonPath("$.estado").value("PUBLICADO"))
				.andExpect(jsonPath("$.destacado").value(true))
				.andExpect(jsonPath("$.categoria.slug").value("teatro"))
				.andExpect(jsonPath("$.lugar").isEmpty())
				.andExpect(jsonPath("$.precio").isEmpty());
	}

	@Test
	void destacarYDesmarcar() throws Exception {
		Evento e = publicado("Festival", dia(3, 21), "musica", null);
		String hasta = dia(10, 0).toString();

		mvc.perform(conToken(patch(URL + "/" + e.getId() + "/destacado")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"destacado\": true, \"destacadoHasta\": \"%s\"}".formatted(hasta)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.destacado").value(true))
				.andExpect(jsonPath("$.destacadoVigente").value(true))
				.andExpect(jsonPath("$.destacadoHasta").isNotEmpty());
		mvc.perform(get("/api/v1/eventos").param("destacado", "true"))
				.andExpect(jsonPath("$.content", hasSize(1)));

		mvc.perform(conToken(patch(URL + "/" + e.getId() + "/destacado")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"destacado\": false, \"destacadoHasta\": \"%s\"}".formatted(hasta)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.destacado").value(false))
				.andExpect(jsonPath("$.destacadoHasta").isEmpty());
	}

	@Test
	void destacarConVencimientoPasadoDa400() throws Exception {
		Evento e = publicado("Festival", dia(3, 21), "musica", null);

		mvc.perform(conToken(patch(URL + "/" + e.getId() + "/destacado")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"destacado\": true, \"destacadoHasta\": \"%s\"}".formatted(dia(-1, 0))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.destacadoHasta").exists());
	}

	@Test
	void destacarRespetaElCupoPorDia() throws Exception {
		Evento pena = publicado("Peña", dia(4, 21), "musica", null);
		pena.setFechaFin(dia(5, 1)); // 21 a 01: es solo del día 4
		destacado(publicado("Recital", dia(4, 10), "musica", null));
		destacado(publicado("Obra", dia(4, 18), "teatro", null));
		Evento rechazado = destacado(evento("Rechazado", dia(5, 18), "teatro", null, EstadoPublicacion.RECHAZADO));
		Evento vencido = destacado(publicado("Vencido", dia(5, 12), "teatro", null));
		vencido.setDestacadoHasta(ahora().minusHours(1));

		marcarDestacado(pena)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.errores.destacado").value(
						"Ya hay 2 eventos destacados el %s (cupo por día: 2)".formatted(
								dia(4, 0).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")))));
		assertThat(eventos.findById(pena.getId()).orElseThrow().isDestacado()).isFalse();

		// el día 5 tiene un rechazado y uno vencido: no cuentan
		marcarDestacado(publicado("Feria", dia(5, 9), "ferias", null)).andExpect(status().isOk());
		marcarDestacado(publicado("Otra feria", dia(5, 15), "ferias", null)).andExpect(status().isOk());
		marcarDestacado(publicado("Tercera feria", dia(5, 20), "ferias", null)).andExpect(status().isConflict());

		// desmarcar o volver a marcar uno que ya cuenta en el cupo siempre se puede
		mvc.perform(conToken(patch(URL + "/" + rechazado.getId() + "/destacado")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"destacado\": false}"))
				.andExpect(status().isOk());
	}

	@Test
	void unEventoDeVariosDiasOcupaElCupoDeTodosSusDias() throws Exception {
		Evento festival = publicado("Festival", dia(6, 10), "musica", null);
		festival.setFechaFin(dia(8, 22));
		marcarDestacado(festival).andExpect(status().isOk());
		destacado(publicado("Show", dia(7, 21), "musica", null));

		marcarDestacado(publicado("Obra", dia(7, 20), "teatro", null)).andExpect(status().isConflict());
		marcarDestacado(publicado("Otra obra", dia(9, 20), "teatro", null)).andExpect(status().isOk());

		// con más cupo entra
		mvc.perform(conToken(put("/api/v1/admin/publicidad/precios")).contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "destacadoArriba": 45000, "entreEventos": 25000, "vidriera": 12000,
								  "eventoDestacado": 6000, "primerMesBonificado": true, "cupoDestacadosPorDia": 3 }
								"""))
				.andExpect(status().isOk());
		marcarDestacado(publicado("Obra 2", dia(7, 20), "teatro", null)).andExpect(status().isOk());
	}

	private Evento destacado(Evento e) {
		e.setDestacado(true);
		return e;
	}

	private ResultActions marcarDestacado(Evento e) throws Exception {
		return mvc.perform(conToken(patch(URL + "/" + e.getId() + "/destacado"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"destacado\": true}"));
	}

	@Test
	void borrar() throws Exception {
		Evento e = publicado("Para borrar", dia(3, 21), "musica", null);

		mvc.perform(conToken(delete(URL + "/" + e.getId()))).andExpect(status().isNoContent());

		assertThat(eventos.findById(e.getId())).isEmpty();
	}

	private ResultActions crear(String json) throws Exception {
		return mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder request) {
		return request.header("Authorization", token);
	}
}
