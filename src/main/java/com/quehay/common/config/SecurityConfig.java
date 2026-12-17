package com.quehay.common.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.quehay.auth.RespuestasDeSeguridad;
import com.quehay.auth.Rol;
import com.quehay.auth.TokenService;

/**
 * Seguridad. API stateless: sin sesión, sin CSRF, sin form login.
 * /api/v1/admin/** exige un JWT (POST /api/v1/auth/login) con rol ADMIN; el resto de /api/v1 es público.
 */
@Configuration
public class SecurityConfig {

	static final String RUTAS_ADMIN = "/api/v1/admin/**";
	private static final String PREFIJO_ADMIN = "/api/v1/admin/";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.csrf(csrf -> csrf.disable())
			.cors(Customizer.withDefaults())
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.formLogin(f -> f.disable())
			.httpBasic(b -> b.disable())
			.oauth2ResourceServer(o -> o
				.bearerTokenResolver(soloEnRutasAdmin())
				.jwt(jwt -> jwt.jwtAuthenticationConverter(rolDesdeElToken()))
				.authenticationEntryPoint(RespuestasDeSeguridad.noAutenticado())
				.accessDeniedHandler(RespuestasDeSeguridad.accesoDenegado()))
			.exceptionHandling(e -> e
				.authenticationEntryPoint(RespuestasDeSeguridad.noAutenticado())
				.accessDeniedHandler(RespuestasDeSeguridad.accesoDenegado()))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
				.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
				.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
				.requestMatchers(RUTAS_ADMIN).hasRole(Rol.ADMIN.name())
				.requestMatchers("/api/v1/**").permitAll()
				// Imágenes subidas (solo lectura). La subida va por /api/v1/eventos/propuestas y /api/v1/admin/media
				.requestMatchers(HttpMethod.GET, "/media/**").permitAll()
				.requestMatchers("/error").permitAll()
				.anyRequest().denyAll());
		return http.build();
	}

	/**
	 * El token solo se lee en /admin: en las rutas públicas un header Authorization viejo o inválido
	 * se ignora en vez de responder 401, así su comportamiento no cambia.
	 */
	private static BearerTokenResolver soloEnRutasAdmin() {
		DefaultBearerTokenResolver resolver = new DefaultBearerTokenResolver();
		return request -> request.getRequestURI().startsWith(request.getContextPath() + PREFIJO_ADMIN)
				? resolver.resolve(request)
				: null;
	}

	/** Claim "rol" del JWT → authority ROLE_<rol>. */
	private static JwtAuthenticationConverter rolDesdeElToken() {
		JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
		roles.setAuthoritiesClaimName(TokenService.CLAIM_ROL);
		roles.setAuthorityPrefix("ROLE_");
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(roles);
		return converter;
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(CorsProperties props) {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(props.allowedOrigins());
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		config.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", config);
		return source;
	}
}
