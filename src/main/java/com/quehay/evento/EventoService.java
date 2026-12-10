package com.quehay.evento;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.common.PaginaResponse;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.common.SolicitudInvalidaException;
import com.quehay.evento.dto.EventoDetalle;
import com.quehay.evento.dto.EventoResumen;
import com.quehay.evento.dto.FiltroEventos;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventoService {

	static final Sort ORDEN_PUBLICO = Sort.by(Sort.Order.asc("fechaInicio"), Sort.Order.asc("id"));
	static final int MAX_PROXIMOS_POR_LUGAR = 20;

	private final EventoRepository eventos;
	private final Clock clock;

	/** Listado público: solo PUBLICADO, sin eventos terminados, orden por fecha de inicio. */
	public PaginaResponse<EventoResumen> listarPublicos(FiltroEventos filtro, int page, int size) {
		if (filtro.desde() != null && filtro.hasta() != null && filtro.hasta().isBefore(filtro.desde())) {
			throw new SolicitudInvalidaException("La fecha 'hasta' no puede ser anterior a 'desde'");
		}
		OffsetDateTime ahora = OffsetDateTime.now(clock);

		OffsetDateTime inicioRango = filtro.desde() == null ? null
				: filtro.desde().atStartOfDay(Fechas.ZONA).toOffsetDateTime();
		OffsetDateTime finRango = filtro.hasta() == null ? null
				: filtro.hasta().plusDays(1).atStartOfDay(Fechas.ZONA).toOffsetDateTime();

		var pagina = eventos.findAll(EventoSpecifications.publicos(filtro, inicioRango, finRango, ahora),
				PageRequest.of(page, size, ORDEN_PUBLICO));
		return PaginaResponse.de(pagina, e -> EventoMapper.aResumen(e, ahora));
	}

	public EventoDetalle obtenerPublico(String slug) {
		return eventos.findBySlugAndEstado(slug, EstadoPublicacion.PUBLICADO)
				.map(e -> EventoMapper.aDetalle(e, OffsetDateTime.now(clock)))
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe el evento '" + slug + "'"));
	}

	/** Cantidad de eventos publicados que no terminaron, por id de lugar. */
	public Map<Long, Long> conteoProximosPorLugar() {
		return eventos.contarProximosPorLugar(EstadoPublicacion.PUBLICADO, OffsetDateTime.now(clock)).stream()
				.collect(Collectors.toMap(EventoRepository.ConteoPorLugar::getLugarId,
						EventoRepository.ConteoPorLugar::getCantidad));
	}

	/** Próximos eventos publicados de un lugar (para el detalle del lugar). */
	public List<EventoResumen> proximosDeLugar(Long lugarId) {
		OffsetDateTime ahora = OffsetDateTime.now(clock);
		return eventos.findProximosPorLugar(lugarId, EstadoPublicacion.PUBLICADO, ahora,
						PageRequest.of(0, MAX_PROXIMOS_POR_LUGAR))
				.stream()
				.map(e -> EventoMapper.aResumen(e, ahora))
				.toList();
	}
}
