package com.quehay.auth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 401 y 403 de Spring Security como ProblemDetail en español, igual que el resto de los errores de la
 * API (estos ocurren en los filtros, antes de llegar al ManejadorErrores).
 */
public final class RespuestasDeSeguridad {

	private RespuestasDeSeguridad() {
	}

	/** Sin token, token vencido, mal firmado o con otro emisor. */
	public static AuthenticationEntryPoint noAutenticado() {
		return (request, response, ex) -> {
			response.setHeader("WWW-Authenticate", "Bearer");
			escribir(response, HttpStatus.UNAUTHORIZED, "No autenticado",
					"Tenés que iniciar sesión como administrador (o la sesión venció).");
		};
	}

	/** Token válido pero sin el rol necesario. */
	public static AccessDeniedHandler accesoDenegado() {
		return (request, response, ex) -> escribir(response, HttpStatus.FORBIDDEN, "Acceso denegado",
				"No tenés permiso para hacer esto.");
	}

	private static void escribir(HttpServletResponse response, HttpStatus status, String titulo, String detalle)
			throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		// Textos fijos (sin datos del request): se puede armar el JSON a mano sin escapar nada
		response.getWriter().write("""
				{"type":"about:blank","title":"%s","status":%d,"detail":"%s"}""".formatted(titulo, status.value(), detalle));
	}
}
