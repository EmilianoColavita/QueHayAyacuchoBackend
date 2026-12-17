package com.quehay.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * Al arrancar, asegura que exista el admin de ADMIN_EMAIL con la contraseña de ADMIN_PASSWORD
 * (se guarda solo el hash BCrypt). Cambiar ADMIN_PASSWORD y reiniciar cambia la contraseña.
 * Si las variables no están, no hace nada (y nadie puede entrar al panel hasta configurarlas).
 */
@Component
@RequiredArgsConstructor
public class AdminInicial implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

	private final AdminProperties props;
	private final UsuarioRepository usuarios;
	private final PasswordEncoder passwordEncoder;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!props.configurado()) {
			log.warn("No se configuraron ADMIN_EMAIL y ADMIN_PASSWORD: no se crea el usuario admin.");
			return;
		}
		usuarios.findByEmailIgnoreCase(props.email()).ifPresentOrElse(usuario -> {
			if (!passwordEncoder.matches(props.password(), usuario.getPasswordHash())) {
				usuario.setPasswordHash(passwordEncoder.encode(props.password()));
				log.info("Se actualizó la contraseña del admin {}", props.email());
			}
		}, () -> {
			usuarios.save(new Usuario(props.email(), passwordEncoder.encode(props.password()), Rol.ADMIN));
			log.info("Se creó el admin {}", props.email());
		});
	}
}
