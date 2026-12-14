package com.quehay.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextosTest {

	@Test
	void normalizaNombres() {
		assertThat(Textos.normalizarNombre("  Peña   Los\tAMIGOS ")).isEqualTo("pena los amigos");
		assertThat(Textos.normalizarNombre("Ñandú Música")).isEqualTo("nandu musica");
		assertThat(Textos.normalizarNombre("   ")).isNull();
		assertThat(Textos.normalizarNombre(null)).isNull();
	}

	@Test
	void normalizaEmails() {
		assertThat(Textos.normalizarEmail(" Marca@Example.COM ")).isEqualTo("marca@example.com");
		assertThat(Textos.normalizarEmail(" ")).isNull();
		assertThat(Textos.normalizarEmail(null)).isNull();
	}
}
