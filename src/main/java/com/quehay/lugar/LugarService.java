package com.quehay.lugar;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.evento.EventoService;
import com.quehay.lugar.dto.LugarDetalle;
import com.quehay.lugar.dto.LugarResumen;

import lombok.RequiredArgsConstructor;

/**
 * Lugares públicos: solo los que tienen al menos un evento publicado.
 * Así un lugar creado por una propuesta que después se rechaza no queda visible.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LugarService {

	private final LugarRepository lugares;
	private final EventoService eventoService;

	public List<LugarResumen> listarPublicos() {
		Map<Long, Long> conteo = eventoService.conteoProximosPorLugar();
		return lugares.findConEventos(EstadoPublicacion.PUBLICADO).stream()
				.map(l -> LugarResumen.de(l, conteo.getOrDefault(l.getId(), 0L)))
				.toList();
	}

	public LugarDetalle obtenerPublico(String slug) {
		Lugar l = lugares.findBySlugConEventos(slug, EstadoPublicacion.PUBLICADO)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe el lugar '" + slug + "'"));
		long cantidad = eventoService.conteoProximosPorLugar().getOrDefault(l.getId(), 0L);
		return new LugarDetalle(l.getId(), l.getSlug(), l.getNombre(), l.getDescripcion(), l.getDireccion(),
				l.getLatitud(), l.getLongitud(), l.getImagenUrl(), l.getInstagram(), l.getGoogleMapsUrl(),
				cantidad, eventoService.proximosDeLugar(l.getId()));
	}
}
