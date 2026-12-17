package com.quehay.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.auth.dto.LoginRequest;
import com.quehay.auth.dto.TokenResponse;

/** Login del admin con email y contraseña; devuelve un JWT. */
@Service
@Transactional(readOnly = true)
public class AuthService {

	private final UsuarioRepository usuarios;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokenService;
	private final LimiteLoginPorIp limite;
	/** Hash de una contraseña cualquiera: si el email no existe se compara igual, para no revelarlo por el tiempo de respuesta. */
	private final String hashFicticio;

	public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, TokenService tokenService,
			LimiteLoginPorIp limite) {
		this.usuarios = usuarios;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
		this.limite = limite;
		this.hashFicticio = passwordEncoder.encode("no-es-una-contrasena-valida");
	}

	public TokenResponse login(LoginRequest datos, String ip) {
		limite.verificar(ip);
		Usuario usuario = usuarios.findByEmailIgnoreCase(datos.email().strip()).orElse(null);
		String hash = usuario == null ? hashFicticio : usuario.getPasswordHash();
		boolean coincide = passwordEncoder.matches(datos.password(), hash);
		if (usuario == null || !coincide) {
			limite.registrarFallo(ip);
			throw new CredencialesInvalidasException();
		}
		limite.registrarExito(ip);
		return new TokenResponse(tokenService.emitir(usuario));
	}
}
