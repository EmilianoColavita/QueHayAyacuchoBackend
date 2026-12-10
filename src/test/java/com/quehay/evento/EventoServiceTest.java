package com.quehay.evento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.common.SolicitudInvalidaException;
import com.quehay.evento.dto.FiltroEventos;

class EventoServiceTest {

	private EventoRepository repo;
	private EventoService service;

	@BeforeEach
	void setUp() {
		repo = mock(EventoRepository.class);
		Clock clock = Clock.fixed(Instant.parse("2026-12-10T15:00:00Z"), Fechas.ZONA);
		service = new EventoService(repo, clock);
	}

	@Test
	void hastaAnteriorADesdeEsInvalido() {
		var filtro = new FiltroEventos(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10), null, null, null,
				null);

		assertThatThrownBy(() -> service.listarPublicos(filtro, 0, 20))
				.isInstanceOf(SolicitudInvalidaException.class)
				.hasMessage("La fecha 'hasta' no puede ser anterior a 'desde'");
		verifyNoInteractions(repo);
	}

	@Test
	@SuppressWarnings("unchecked")
	void listarPideLaPaginaOrdenadaPorFechaDeInicio() {
		when(repo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());

		var resultado = service.listarPublicos(new FiltroEventos(null, null, null, null, null, null), 2, 15);

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(repo).findAll(any(Specification.class), pageable.capture());
		assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
		assertThat(pageable.getValue().getPageSize()).isEqualTo(15);
		assertThat(pageable.getValue().getSort()).isEqualTo(EventoService.ORDEN_PUBLICO);
		assertThat(resultado.content()).isEmpty();
	}

	@Test
	@SuppressWarnings("unchecked")
	void listarArmaLaPaginaDeRespuesta() {
		when(repo.findAll(any(Specification.class), any(Pageable.class)))
				.thenAnswer(inv -> new PageImpl<Evento>(java.util.List.of(), inv.getArgument(1), 41));

		var resultado = service.listarPublicos(new FiltroEventos(null, null, null, null, null, null), 0, 20);

		assertThat(resultado.totalElements()).isEqualTo(41);
		assertThat(resultado.totalPages()).isEqualTo(3);
		assertThat(resultado.page()).isZero();
		assertThat(resultado.size()).isEqualTo(20);
	}

	@Test
	void eventoNoPublicadoNoSeEncuentra() {
		when(repo.findBySlugAndEstado("propuesta", EstadoPublicacion.PUBLICADO)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.obtenerPublico("propuesta"))
				.isInstanceOf(RecursoNoEncontradoException.class)
				.hasMessage("No existe el evento 'propuesta'");
	}
}
