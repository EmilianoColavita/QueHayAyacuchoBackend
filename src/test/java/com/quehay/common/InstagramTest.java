package com.quehay.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class InstagramTest {

	@ParameterizedTest
	@ValueSource(strings = {
			"usuario.local_1",
			"@usuario.local_1",
			" @Usuario.Local_1 ",
			"instagram.com/usuario.local_1",
			"https://instagram.com/usuario.local_1/",
			"https://www.instagram.com/Usuario.Local_1/?igsh=abc123",
			"http://m.instagram.com/usuario.local_1#top" })
	void normalizaAlUsuarioSolo(String entrada) {
		assertThat(Instagram.normalizar(entrada)).contains("usuario.local_1");
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "   " })
	void vacioEsNulo(String entrada) {
		assertThat(Instagram.normalizar(entrada)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "con espacios", "https://facebook.com/usuario", "usuario!", "@",
			"un_usuario_demasiado_largo_para_ig" })
	void rechazaLoQueNoEsUnUsuario(String entrada) {
		assertThatThrownBy(() -> Instagram.normalizar(entrada))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("El usuario de Instagram no es válido");
	}
}
