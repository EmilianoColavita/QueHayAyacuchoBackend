package com.quehay.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminInicialTest {

	private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
	private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

	@Test
	void creaElAdminConLaContrasenaHasheada() {
		when(usuarios.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.empty());

		new AdminInicial(new AdminProperties(" Admin@Example.com ", "una-clave-larga-1"), usuarios, encoder).run(null);

		ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
		verify(usuarios).save(guardado.capture());
		assertThat(guardado.getValue().getEmail()).isEqualTo("admin@example.com");
		assertThat(guardado.getValue().getRol()).isEqualTo(Rol.ADMIN);
		assertThat(guardado.getValue().getPasswordHash()).isNotEqualTo("una-clave-larga-1");
		assertThat(encoder.matches("una-clave-larga-1", guardado.getValue().getPasswordHash())).isTrue();
	}

	@Test
	void siCambioLaContrasenaLaActualiza() {
		Usuario existente = new Usuario("admin@example.com", encoder.encode("la-clave-vieja-1"), Rol.ADMIN);
		when(usuarios.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(existente));

		new AdminInicial(new AdminProperties("admin@example.com", "la-clave-nueva-1"), usuarios, encoder).run(null);

		assertThat(encoder.matches("la-clave-nueva-1", existente.getPasswordHash())).isTrue();
		verify(usuarios, never()).save(any());
	}

	@Test
	void sinVariablesNoHaceNada() {
		new AdminInicial(new AdminProperties("", ""), usuarios, encoder).run(null);
		new AdminInicial(new AdminProperties("admin@example.com", null), usuarios, encoder).run(null);

		verifyNoInteractions(usuarios);
	}

	@Test
	void exigeUnaContrasenaDeAlMenos12Caracteres() {
		assertThatThrownBy(() -> new AdminProperties("admin@example.com", "corta"))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void noMuestraLaContrasenaEnToString() {
		assertThat(new AdminProperties("admin@example.com", "una-clave-larga-1").toString())
				.doesNotContain("una-clave-larga-1");
	}
}
