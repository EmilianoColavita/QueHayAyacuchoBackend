package com.quehay.common;

import java.time.OffsetDateTime;
import java.time.ZoneId;

import com.quehay.QueHayApplication;

/** Utilidades de fechas del dominio (siempre en hora de Ayacucho). */
public final class Fechas {

	public static final ZoneId ZONA = ZoneId.of(QueHayApplication.ZONA_HORARIA);

	private Fechas() {
	}

	/** Expresa el instante con el offset de Argentina (-03:00) para la API. */
	public static OffsetDateTime enZonaLocal(OffsetDateTime fecha) {
		return fecha == null ? null : fecha.atZoneSameInstant(ZONA).toOffsetDateTime();
	}
}
