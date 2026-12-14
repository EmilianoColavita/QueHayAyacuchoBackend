package com.quehay.media;

import java.time.Duration;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sirve los archivos del almacenamiento local en /media/** (solo lectura).
 * Los nombres son UUID que nunca cambian, así que se cachean un año como inmutables.
 * El ResourceHttpRequestHandler de Spring ya rechaza rutas con "..", "%2e%2e", etc.
 */
@Configuration
public class MediaWebConfig implements WebMvcConfigurer {

	private final AlmacenamientoLocal almacenamiento;

	public MediaWebConfig(AlmacenamientoLocal almacenamiento) {
		this.almacenamiento = almacenamiento;
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/media/**")
				.addResourceLocations(almacenamiento.raiz().toUri().toString())
				.setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
	}
}
