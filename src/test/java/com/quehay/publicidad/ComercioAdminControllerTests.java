package com.quehay.publicidad;

import static com.quehay.publicidad.ComerciosDePrueba.comercio;
import static com.quehay.publicidad.ComerciosDePrueba.hoy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.quehay.IntegracionTest;

class ComercioAdminControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/admin/comercios";

	@Autowired
	private ComercioRepository comercios;

	@Autowired
	private ClicDiarioRepository clics;

	private String token;

	@BeforeEach
	void setUp() {
		token = bearerAdmin();
	}

	@Test
	void sinTokenDa401() throws Exception {
		mvc.perform(get(URL)).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/admin/publicidad/precios")).andExpect(status().isUnauthorized());
	}

	@Test
	void crearConLosValoresPorDefecto() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "nombre": " Disqueria El Surco ", "rubro": "Música", "texto": "Vinilos y cuerdas",
						  "destinoTipo": "WHATSAPP", "destinoUrl": "+54 9 2296 12-3456",
						  "espacio": "ENTRE_EVENTOS", "categorias": ["musica"], "bonificado": true }
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.nombre").value("Disqueria El Surco"))
				.andExpect(jsonPath("$.destinoUrl").value("https://wa.me/5492296123456"))
				.andExpect(jsonPath("$.categorias", contains("musica")))
				.andExpect(jsonPath("$.abonoMensual").value(25000))
				.andExpect(jsonPath("$.vigenteDesde").value(hoy().toString()))
				.andExpect(jsonPath("$.vigenteHasta").value(hoy().plusMonths(1).minusDays(1).toString()))
				.andExpect(jsonPath("$.bonificado").value(true))
				.andExpect(jsonPath("$.activo").value(true))
				.andExpect(jsonPath("$.vigente").value(true));

		mvc.perform(get("/api/v1/anuncios").param("espacio", "ENTRE_EVENTOS"))
				.andExpect(jsonPath("$[*].comercio", contains("Disqueria El Surco")));
	}

	@Test
	void sinBonificarNoSeMuestraHastaElPrimerPago() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "nombre": "Kiosco", "rubro": "Kiosco", "texto": "Abierto 24 h",
						  "destinoTipo": "INSTAGRAM", "destinoUrl": "@KioscoAyacucho", "espacio": "VIDRIERA" }
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.destinoUrl").value("https://www.instagram.com/kioscoayacucho/"))
				.andExpect(jsonPath("$.abonoMensual").value(12000))
				.andExpect(jsonPath("$.vigenteHasta").isEmpty())
				.andExpect(jsonPath("$.vigente").value(false));
	}

	@Test
	void crearValidaLosDatos() throws Exception {
		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "nombre": "", "rubro": "X", "texto": "%s", "destinoTipo": "WEB",
						  "destinoUrl": "https://example.com" }
						""".formatted("x".repeat(61))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"))
				.andExpect(jsonPath("$.errores.texto").value("El texto del anuncio no puede superar los 60 caracteres"))
				.andExpect(jsonPath("$.errores.espacio").value("El espacio es obligatorio"));

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "nombre": "A", "rubro": "B", "texto": "C", "destinoTipo": "WEB",
						  "destinoUrl": "example.com", "espacio": "VIDRIERA" }
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.destinoUrl").exists());

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "nombre": "A", "rubro": "B", "texto": "C", "destinoTipo": "WEB",
						  "destinoUrl": "https://example.com", "espacio": "VIDRIERA", "categorias": ["cine"] }
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.categorias").value("La categoría 'cine' no existe"));

		mvc.perform(conToken(post(URL)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "nombre": "A", "rubro": "B", "texto": "C", "destinoTipo": "WEB",
						  "destinoUrl": "https://example.com", "espacio": "VIDRIERA", "logoUrl": "https://otro.com/x.png" }
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.logoUrl").exists());
	}

	@Test
	void editarListarYBorrar() throws Exception {
		Comercio c = comercio(comercios, categorias, "Bar", Espacio.VIDRIERA, 10, "musica");

		mvc.perform(conToken(put(URL + "/" + c.getId())).contentType(MediaType.APPLICATION_JSON).content("""
						{ "nombre": "Bar Nuevo", "rubro": "Bar", "texto": "Tragos", "destinoTipo": "WEB",
						  "destinoUrl": "https://example.com/bar", "espacio": "ENTRE_EVENTOS", "abonoMensual": 20000,
						  "vigenteDesde": "%s", "vigenteHasta": "%s", "activo": false, "notas": "Pausado" }
						""".formatted(hoy().minusDays(3), hoy().plusDays(20))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Bar Nuevo"))
				.andExpect(jsonPath("$.espacio").value("ENTRE_EVENTOS"))
				.andExpect(jsonPath("$.categorias", hasSize(0)))
				.andExpect(jsonPath("$.abonoMensual").value(20000))
				.andExpect(jsonPath("$.activo").value(false))
				.andExpect(jsonPath("$.vigente").value(false))
				.andExpect(jsonPath("$.diasRestantes").value(20));

		mvc.perform(conToken(get(URL)).param("espacio", "ENTRE_EVENTOS"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].nombre", contains("Bar Nuevo")));
		mvc.perform(conToken(get(URL)).param("espacio", "VIDRIERA")).andExpect(jsonPath("$", hasSize(0)));

		mvc.perform(conToken(delete(URL + "/" + c.getId()))).andExpect(status().isNoContent());
		assertThat(comercios.findById(c.getId())).isEmpty();
		mvc.perform(conToken(get(URL + "/" + c.getId()))).andExpect(status().isNotFound());
	}

	@Test
	void elPagoDeUnAbonoVigenteExtiendeLaVigenciaUnMes() throws Exception {
		Comercio c = comercio(comercios, categorias, "Pizzeria", Espacio.ENTRE_EVENTOS, 3);
		c.setBonificado(true);
		String hastaNuevo = hoy().plusDays(3).plusMonths(1).toString();

		mvc.perform(conToken(post(URL + "/" + c.getId() + "/pagos")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.monto").value(25000))
				.andExpect(jsonPath("$.fecha").value(hoy().toString()))
				.andExpect(jsonPath("$.periodoHasta").value(hastaNuevo));

		mvc.perform(conToken(get(URL + "/" + c.getId())))
				.andExpect(jsonPath("$.vigenteHasta").value(hastaNuevo))
				.andExpect(jsonPath("$.bonificado").value(false));

		mvc.perform(conToken(post(URL + "/" + c.getId() + "/pagos")).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"monto\": 20000, \"fecha\": \"%s\" }".formatted(hoy().minusDays(1))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.monto").value(20000))
				.andExpect(jsonPath("$.periodoHasta").value(hoy().plusDays(3).plusMonths(1).plusMonths(1).toString()));

		mvc.perform(conToken(get(URL + "/" + c.getId() + "/pagos")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].monto", contains(25000, 20000)));
	}

	@Test
	void elPagoDeUnAbonoVencidoArrancaHoyYVuelveAMostrarElAnuncio() throws Exception {
		Comercio c = comercio(comercios, categorias, "Ferreteria", Espacio.VIDRIERA, -10);

		mvc.perform(conToken(post(URL + "/" + c.getId() + "/pagos")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.monto").value(25000))
				.andExpect(jsonPath("$.periodoHasta").value(hoy().plusMonths(1).minusDays(1).toString()));

		mvc.perform(get("/api/v1/anuncios").param("espacio", "VIDRIERA"))
				.andExpect(jsonPath("$[*].comercio", contains("Ferreteria")));
	}

	@Test
	void pagoValidaElMonto() throws Exception {
		Comercio c = comercio(comercios, categorias, "Kiosco", Espacio.VIDRIERA, 3);
		mvc.perform(conToken(post(URL + "/" + c.getId() + "/pagos")).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"monto\": -1 }"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.monto").exists());
		mvc.perform(conToken(post(URL + "/999999/pagos"))).andExpect(status().isNotFound());
	}

	@Test
	void clicsPorDiaConCerosYTotal() throws Exception {
		Comercio c = comercio(comercios, categorias, "Heladeria", Espacio.VIDRIERA, 10);
		clics.sumarClic(c.getId(), hoy().minusDays(2));
		clics.sumarClic(c.getId(), hoy().minusDays(2));
		clics.sumarClic(c.getId(), hoy());
		clics.sumarClic(c.getId(), hoy().minusDays(10)); // fuera del rango pedido

		mvc.perform(conToken(get(URL + "/" + c.getId() + "/clics"))
						.param("desde", hoy().minusDays(3).toString()).param("hasta", hoy().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.desde").value(hoy().minusDays(3).toString()))
				.andExpect(jsonPath("$.hasta").value(hoy().toString()))
				.andExpect(jsonPath("$.total").value(3))
				.andExpect(jsonPath("$.dias[*].clics", contains(0, 2, 0, 1)))
				.andExpect(jsonPath("$.dias[1].fecha").value(hoy().minusDays(2).toString()));

		mvc.perform(conToken(get(URL + "/" + c.getId() + "/clics")))
				.andExpect(jsonPath("$.dias", hasSize(30)))
				.andExpect(jsonPath("$.total").value(4));

		mvc.perform(conToken(get(URL + "/" + c.getId() + "/clics"))
						.param("desde", hoy().toString()).param("hasta", hoy().minusDays(1).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.desde").exists());
	}

	@Test
	void cobrosProximosIncluyeLosQueVencenProntoYLosVencidos() throws Exception {
		comercio(comercios, categorias, "Vence en 7", Espacio.VIDRIERA, 7);
		comercio(comercios, categorias, "Vence en 8", Espacio.VIDRIERA, 8);
		comercio(comercios, categorias, "Vencido", Espacio.VIDRIERA, -2);
		comercio(comercios, categorias, "Vence hoy", Espacio.VIDRIERA, 0);
		comercio(comercios, categorias, "Inactivo", Espacio.VIDRIERA, 1).setActivo(false);

		mvc.perform(conToken(get("/api/v1/admin/cobros/proximos")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].nombre", contains("Vencido", "Vence hoy", "Vence en 7")))
				.andExpect(jsonPath("$[0].diasRestantes").value(-2))
				.andExpect(jsonPath("$[0].destinoUrl").isNotEmpty());

		mvc.perform(conToken(get("/api/v1/admin/cobros/proximos")).param("dias", "8"))
				.andExpect(jsonPath("$", hasSize(4)));
		mvc.perform(conToken(get("/api/v1/admin/cobros/proximos")).param("dias", "-1"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void preciosSeLeenYSeActualizan() throws Exception {
		String precios = "/api/v1/admin/publicidad/precios";
		mvc.perform(conToken(get(precios)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.destacadoArriba").value(45000));

		mvc.perform(conToken(put(precios)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "destacadoArriba": 50000, "entreEventos": 30000, "vidriera": 15000, "eventoDestacado": 7000,
						  "primerMesBonificado": false, "cupoDestacadosPorDia": 3 }
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.destacadoArriba").value(50000))
				.andExpect(jsonPath("$.cupoDestacadosPorDia").value(3));

		mvc.perform(get("/api/v1/publicidad/precios"))
				.andExpect(jsonPath("$.entreEventos").value(30000))
				.andExpect(jsonPath("$.primerMesBonificado").value(false));

		mvc.perform(conToken(put(precios)).contentType(MediaType.APPLICATION_JSON).content("""
						{ "destacadoArriba": -1, "entreEventos": 30000, "vidriera": 15000, "eventoDestacado": 7000,
						  "primerMesBonificado": false }
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.destacadoArriba").exists())
				.andExpect(jsonPath("$.errores.cupoDestacadosPorDia").exists());
	}

	private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder request) {
		return request.header("Authorization", token);
	}
}
