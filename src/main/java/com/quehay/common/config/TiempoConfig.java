package com.quehay.common.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.quehay.common.Fechas;

/** Reloj inyectable: los services usan OffsetDateTime.now(clock) para poder testear "hoy". */
@Configuration
public class TiempoConfig {

	@Bean
	Clock clock() {
		return Clock.system(Fechas.ZONA);
	}
}
