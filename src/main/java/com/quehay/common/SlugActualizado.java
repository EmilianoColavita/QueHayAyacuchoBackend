package com.quehay.common;

import java.time.OffsetDateTime;

/** Proyección slug + última modificación (sitemap). */
public interface SlugActualizado {

	String getSlug();

	OffsetDateTime getActualizadoEn();
}
