package com.quehay.noticia.dto;

import java.time.OffsetDateTime;

import com.quehay.common.Fechas;
import com.quehay.noticia.Noticia;

public record NoticiaDetalle(Long id, String slug, String titulo, String resumen, String contenido,
		String imagenUrl, OffsetDateTime publicadaEn) {

	public static NoticiaDetalle de(Noticia n) {
		return new NoticiaDetalle(n.getId(), n.getSlug(), n.getTitulo(), n.getResumen(), n.getContenido(),
				n.getImagenUrl(), Fechas.enZonaLocal(n.getPublicadaEn()));
	}
}
