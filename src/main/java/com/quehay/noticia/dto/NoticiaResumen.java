package com.quehay.noticia.dto;

import java.time.OffsetDateTime;

import com.quehay.common.Fechas;
import com.quehay.noticia.Noticia;

public record NoticiaResumen(Long id, String slug, String titulo, String resumen, String imagenUrl,
		OffsetDateTime publicadaEn) {

	public static NoticiaResumen de(Noticia n) {
		return new NoticiaResumen(n.getId(), n.getSlug(), n.getTitulo(), n.getResumen(), n.getImagenUrl(),
				Fechas.enZonaLocal(n.getPublicadaEn()));
	}
}
