package com.quehay.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Swagger UI en /swagger-ui.html, spec en /v3/api-docs. */
@Configuration
public class OpenApiConfig {

	/** Nombre del esquema de seguridad que usan los controllers de /admin ({@code @SecurityRequirement}). */
	public static final String JWT_ADMIN = "jwtAdmin";

	@Bean
	OpenAPI openApi() {
		return new OpenAPI()
				.info(new Info()
						.title("Que hay Ayacucho — API")
						.version("v1")
						.description("Agenda cultural de Ayacucho (Bs. As.): eventos, lugares, categorías y noticias. "
								+ "Fechas en ISO-8601 con offset (hora de Argentina). "
								+ "Los endpoints /admin exigen el JWT de POST /auth/login (botón Authorize)."))
				.components(new Components().addSecuritySchemes(JWT_ADMIN, new SecurityScheme()
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT")));
	}
}
