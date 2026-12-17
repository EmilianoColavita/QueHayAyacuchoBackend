package com.quehay.auth;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.auth.dto.LoginRequest;
import com.quehay.auth.dto.TokenResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Login del administrador")
public class AuthController {

	private final AuthService service;

	@PostMapping("/login")
	@Operation(summary = "Login del admin",
			description = "Devuelve un JWT para mandar en `Authorization: Bearer <token>` a los endpoints `/admin`. "
					+ "Vence a las 8 h (configurable). Tras 10 intentos fallidos en 15 minutos desde la misma IP "
					+ "responde 429 hasta que pase la ventana.")
	@ApiResponse(responseCode = "200", description = "Login correcto")
	@ApiResponse(responseCode = "401", description = "Email o contraseña incorrectos",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "429", description = "Demasiados intentos fallidos (header Retry-After)",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	public TokenResponse login(@RequestBody @Valid LoginRequest datos, HttpServletRequest request) {
		return service.login(datos, request.getRemoteAddr());
	}
}
