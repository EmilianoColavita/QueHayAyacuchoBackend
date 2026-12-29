package com.quehay.publicidad;

import static com.quehay.publicidad.ComerciosDePrueba.comercio;
import static com.quehay.publicidad.ComerciosDePrueba.hoy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.quehay.IntegracionTest;

class AnuncioControllerTests extends IntegracionTest {

	@Autowired
	private ComercioRepository comercios;

	@Autowired
	private ClicDiarioRepository clics;

	@Test
	void devuelveSoloLosVigentesDelEspacioSinDestinoNiMontos() throws Exception {
		comercio(comercios, categorias, "Pizzeria", Espacio.ENTRE_EVENTOS, 10);
		comercio(comercios, categorias, "Vencido", Espacio.ENTRE_EVENTOS, -1);
		comercio(comercios, categorias, "Vence hoy", Espacio.ENTRE_EVENTOS, 0);
		comercio(comercios, categorias, "Otro espacio", Espacio.VIDRIERA, 10);
		Comercio inactivo = comercio(comercios, categorias, "Inactivo", Espacio.ENTRE_EVENTOS, 10);
		inactivo.setActivo(false);
		Comercio futuro = comercio(comercios, categorias, "Futuro", Espacio.ENTRE_EVENTOS, 40);
		futuro.setVigenteDesde(hoy().plusDays(1));
		Comercio sinCobrar = comercio(comercios, categorias, "Sin cobrar", Espacio.ENTRE_EVENTOS, 0);
		sinCobrar.setVigenteHasta(null);

		mvc.perform(get("/api/v1/anuncios").param("espacio", "ENTRE_EVENTOS"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].comercio", contains("Pizzeria", "Vence hoy")))
				.andExpect(jsonPath("$[0].id").isNumber())
				.andExpect(jsonPath("$[0].rubro").value("Rubro de Pizzeria"))
				.andExpect(jsonPath("$[0].texto").value("Texto de Pizzeria"))
				.andExpect(jsonPath("$[0].espacio").value("ENTRE_EVENTOS"))
				.andExpect(jsonPath("$[0].logoUrl").isEmpty())
				.andExpect(jsonPath("$[0].destinoUrl").doesNotExist())
				.andExpect(jsonPath("$[0].abonoMensual").doesNotExist());
	}

	@Test
	void conCategoriaPrimeroLosQueApuntanAEsaYDespuesLosGenerales() throws Exception {
		comercio(comercios, categorias, "General", Espacio.ENTRE_EVENTOS, 10);
		comercio(comercios, categorias, "De teatro", Espacio.ENTRE_EVENTOS, 10, "teatro");
		comercio(comercios, categorias, "De musica", Espacio.ENTRE_EVENTOS, 10, "musica", "ferias");

		mvc.perform(get("/api/v1/anuncios").param("espacio", "ENTRE_EVENTOS").param("categoria", "musica"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].comercio", contains("De musica", "General")));

		mvc.perform(get("/api/v1/anuncios").param("espacio", "ENTRE_EVENTOS"))
				.andExpect(jsonPath("$", hasSize(3)));
	}

	@Test
	void destacadoArribaMuestraUnSoloComercio() throws Exception {
		comercio(comercios, categorias, "Primero", Espacio.DESTACADO_ARRIBA, 10);
		comercio(comercios, categorias, "Segundo", Espacio.DESTACADO_ARRIBA, 10, "teatro");

		mvc.perform(get("/api/v1/anuncios").param("espacio", "DESTACADO_ARRIBA"))
				.andExpect(jsonPath("$[*].comercio", contains("Primero")));
		mvc.perform(get("/api/v1/anuncios").param("espacio", "DESTACADO_ARRIBA").param("categoria", "teatro"))
				.andExpect(jsonPath("$[*].comercio", contains("Segundo")));
	}

	@Test
	void espacioObligatorioYValido() throws Exception {
		mvc.perform(get("/api/v1/anuncios")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/anuncios").param("espacio", "COSTADO")).andExpect(status().isBadRequest());
	}

	@Test
	void elClicSumaAlContadorDelDiaYDevuelveElDestino() throws Exception {
		Comercio c = comercio(comercios, categorias, "Heladeria", Espacio.VIDRIERA, 10);

		for (int i = 0; i < 3; i++) {
			mvc.perform(post("/api/v1/anuncios/" + c.getId() + "/clic"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.destinoUrl").value("https://example.com/heladeria"));
		}

		assertThat(clics.findEntre(c.getId(), hoy(), hoy()))
				.singleElement()
				.satisfies(d -> assertThat(d.getClics()).isEqualTo(3));
	}

	@Test
	void elClicDeUnAnuncioNoVigenteDa404YNoCuenta() throws Exception {
		Comercio vencido = comercio(comercios, categorias, "Vencido", Espacio.VIDRIERA, -1);

		mvc.perform(post("/api/v1/anuncios/" + vencido.getId() + "/clic"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
		mvc.perform(post("/api/v1/anuncios/999999/clic")).andExpect(status().isNotFound());

		assertThat(clics.findEntre(vencido.getId(), hoy().minusDays(10), hoy())).isEmpty();
	}

	@Test
	void preciosConLosValoresIniciales() throws Exception {
		mvc.perform(get("/api/v1/publicidad/precios"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.destacadoArriba").value(45000))
				.andExpect(jsonPath("$.entreEventos").value(25000))
				.andExpect(jsonPath("$.vidriera").value(12000))
				.andExpect(jsonPath("$.eventoDestacado").value(6000))
				.andExpect(jsonPath("$.primerMesBonificado").value(true))
				.andExpect(jsonPath("$.cupoDestacadosPorDia").value(2));
	}
}
