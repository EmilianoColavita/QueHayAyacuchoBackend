package com.quehay.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import com.quehay.auth.dto.LoginRequest;

class AuthServiceTest {

	private static final String SECRETO = "un-secreto-de-prueba-de-mas-de-32-caracteres";

	private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
	private UsuarioRepository usuarios;
	private AuthService service;
	private JwtDecoder decoder;

	@BeforeEach
	void setUp() {
		usuarios = mock(UsuarioRepository.class);
		JwtProperties props = new JwtProperties(SECRETO, Duration.ofHours(8), null);
		JwtConfig config = new JwtConfig();
		var clave = config.claveJwt(props, new StandardEnvironment());
		decoder = config.jwtDecoder(clave, props);
		TokenService tokens = new TokenService(config.jwtEncoder(clave), props, Clock.system(ZoneOffset.UTC));
		service = new AuthService(usuarios, encoder, tokens,
				new LimiteLoginPorIp(new LoginProperties(10, Duration.ofMinutes(15)), Clock.systemUTC()));
	}

	@Test
	void emiteUnTokenConElEmailYElRol() {
		when(usuarios.findByEmailIgnoreCase("admin@example.com"))
				.thenReturn(Optional.of(new Usuario("admin@example.com", encoder.encode("clave-correcta"), Rol.ADMIN)));

		String token = service.login(new LoginRequest(" admin@example.com ", "clave-correcta"), "1.1.1.1").token();

		Jwt jwt = decoder.decode(token);
		assertThat(jwt.getSubject()).isEqualTo("admin@example.com");
		assertThat(jwt.getClaimAsString(TokenService.CLAIM_ROL)).isEqualTo("ADMIN");
		assertThat(jwt.getClaimAsString("iss")).isEqualTo("que-hay-ayacucho");
		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(8));
		assertThat(jwt.getExpiresAt()).isAfter(Instant.now());
	}

	@Test
	void contrasenaIncorrectaOEmailInexistenteFallanIgual() {
		when(usuarios.findByEmailIgnoreCase("admin@example.com"))
				.thenReturn(Optional.of(new Usuario("admin@example.com", encoder.encode("clave-correcta"), Rol.ADMIN)));
		when(usuarios.findByEmailIgnoreCase("nadie@example.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.login(new LoginRequest("admin@example.com", "otra"), "1.1.1.1"))
				.isInstanceOf(CredencialesInvalidasException.class);
		assertThatThrownBy(() -> service.login(new LoginRequest("nadie@example.com", "clave-correcta"), "1.1.1.1"))
				.isInstanceOf(CredencialesInvalidasException.class);
	}

	@Test
	void elSecretoTieneQueTenerAlMenos32Caracteres() {
		assertThatThrownBy(() -> new JwtProperties("corto", null, null)).isInstanceOf(IllegalArgumentException.class);
		assertThat(new JwtProperties("  ", null, null).secreto()).isNull();
	}

	@Test
	void enProdSinSecretoNoArranca() {
		var entorno = new StandardEnvironment();
		entorno.setActiveProfiles("prod");

		assertThatThrownBy(() -> new JwtConfig().claveJwt(new JwtProperties(null, null, null), entorno))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("JWT_SECRET");
	}

	@Test
	void enDevSinSecretoUsaUnaClaveAlAzar() {
		var config = new JwtConfig();
		var props = new JwtProperties(null, null, null);
		assertThat(config.claveJwt(props, new StandardEnvironment()).getEncoded())
				.hasSize(32)
				.isNotEqualTo(config.claveJwt(props, new StandardEnvironment()).getEncoded());
	}
}
