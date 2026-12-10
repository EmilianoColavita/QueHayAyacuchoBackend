package com.quehay.lugar;

import java.util.List;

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
		return lugares.findConEventos(EstadoPublicacion.PUBLICADO).stream().map(LugarResumen::de).toList();
	}

	public LugarDetalle obtenerPublico(String slug) {
		Lugar l = lugares.findBySlugConEventos(slug, EstadoPublicacion.PUBLICADO)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe el lugar '" + slug + "'"));
		return new LugarDetalle(l.getId(), l.getSlug(), l.getNombre(), l.getDescripcion(), l.getDireccion(),
				l.getLatitud(), l.getLongitud(), l.getImagenUrl(), l.getInstagram(), l.getGoogleMapsUrl(),
				eventoService.proximosDeLugar(l.getId()));
	}
}
