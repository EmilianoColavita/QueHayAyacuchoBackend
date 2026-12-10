package com.quehay.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;

import org.junit.jupiter.api.Test;

class SlugsTest {

	@Test
	void quitaTildesYPasaAMinusculas() {
		assertThat(Slugs.slugify("Peña Folklórica en Ayacucho")).isEqualTo("pena-folklorica-en-ayacucho");
	}

	@Test
	void reemplazaSignosYEspaciosPorUnSoloGuion() {
		assertThat(Slugs.slugify("  \"La casa de Bernarda Alba\" — elenco local!! "))
				.isEqualTo("la-casa-de-bernarda-alba-elenco-local");
	}

	@Test
	void conservaNumeros() {
		assertThat(Slugs.slugify("Maratón 5K y 10K")).isEqualTo("maraton-5k-y-10k");
	}

	@Test
	void textoVacioOSinCaracteresValidosFalla() {
		assertThatThrownBy(() -> Slugs.slugify("   ")).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> Slugs.slugify("¡¿?!")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void slugUnicoAgregaSufijoSiExiste() {
		Set<String> existentes = Set.of("feria", "feria-2");
		assertThat(Slugs.slugUnico("Feria", existentes::contains)).isEqualTo("feria-3");
		assertThat(Slugs.slugUnico("Teatro", existentes::contains)).isEqualTo("teatro");
	}
}
