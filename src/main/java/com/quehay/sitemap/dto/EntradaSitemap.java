package com.quehay.sitemap.dto;

import java.time.OffsetDateTime;

import com.quehay.common.Fechas;
import com.quehay.common.SlugActualizado;

public record EntradaSitemap(String slug, OffsetDateTime actualizadoEn) {

	public static EntradaSitemap de(SlugActualizado p) {
		return new EntradaSitemap(p.getSlug(), Fechas.enZonaLocal(p.getActualizadoEn()));
	}
}
