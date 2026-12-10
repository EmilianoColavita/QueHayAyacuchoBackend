package com.quehay.sitemap.dto;

import java.util.List;

/**
 * Todo lo indexable: eventos publicados (también los que ya pasaron, su página sigue respondiendo),
 * lugares con eventos publicados y noticias publicadas.
 */
public record SitemapResponse(List<EntradaSitemap> eventos, List<EntradaSitemap> lugares,
		List<EntradaSitemap> noticias) {
}
