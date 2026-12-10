package com.quehay.noticia;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.PaginaResponse;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.noticia.dto.NoticiaDetalle;
import com.quehay.noticia.dto.NoticiaResumen;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticiaService {

	static final Sort ORDEN_PUBLICO = Sort.by(Sort.Order.desc("publicadaEn"), Sort.Order.desc("id"));

	private final NoticiaRepository noticias;
	private final Clock clock;

	public PaginaResponse<NoticiaResumen> listarPublicas(int page, int size) {
		var pagina = noticias.findByEstadoAndPublicadaEnLessThanEqual(EstadoPublicacion.PUBLICADO,
				OffsetDateTime.now(clock), PageRequest.of(page, size, ORDEN_PUBLICO));
		return PaginaResponse.de(pagina, NoticiaResumen::de);
	}

	public NoticiaDetalle obtenerPublica(String slug) {
		return noticias.findBySlugAndEstadoAndPublicadaEnLessThanEqual(slug, EstadoPublicacion.PUBLICADO,
						OffsetDateTime.now(clock))
				.map(NoticiaDetalle::de)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe la noticia '" + slug + "'"));
	}
}
