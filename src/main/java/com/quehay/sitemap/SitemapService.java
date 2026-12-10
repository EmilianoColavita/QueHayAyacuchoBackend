package com.quehay.sitemap;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.EstadoPublicacion;
import com.quehay.evento.EventoRepository;
import com.quehay.lugar.LugarRepository;
import com.quehay.noticia.NoticiaRepository;
import com.quehay.sitemap.dto.EntradaSitemap;
import com.quehay.sitemap.dto.SitemapResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SitemapService {

	private final EventoRepository eventos;
	private final LugarRepository lugares;
	private final NoticiaRepository noticias;
	private final Clock clock;

	public SitemapResponse generar() {
		var publicado = EstadoPublicacion.PUBLICADO;
		return new SitemapResponse(
				eventos.findParaSitemap(publicado).stream().map(EntradaSitemap::de).toList(),
				lugares.findParaSitemap(publicado).stream().map(EntradaSitemap::de).toList(),
				noticias.findParaSitemap(publicado, OffsetDateTime.now(clock)).stream().map(EntradaSitemap::de)
						.toList());
	}
}
