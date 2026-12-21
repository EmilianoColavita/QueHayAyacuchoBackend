package com.quehay.noticia.dto;

import java.time.OffsetDateTime;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.noticia.Noticia;

/**
 * Noticia completa para el panel de admin. {@code visible} indica si hoy aparece en la API pública
 * (PUBLICADO y con {@code publicadaEn} ya alcanzada; una publicada a futuro está programada).
 */
public record NoticiaAdmin(Long id, String slug, String titulo, String resumen, String contenido, String imagenUrl,
		OffsetDateTime publicadaEn, EstadoPublicacion estado, boolean visible, OffsetDateTime actualizadoEn) {

	public static NoticiaAdmin de(Noticia n, OffsetDateTime ahora) {
		boolean visible = n.getEstado() == EstadoPublicacion.PUBLICADO && n.getPublicadaEn() != null
				&& !n.getPublicadaEn().isAfter(ahora);
		return new NoticiaAdmin(n.getId(), n.getSlug(), n.getTitulo(), n.getResumen(), n.getContenido(),
				n.getImagenUrl(), Fechas.enZonaLocal(n.getPublicadaEn()), n.getEstado(), visible,
				Fechas.enZonaLocal(n.getActualizadoEn()));
	}
}
