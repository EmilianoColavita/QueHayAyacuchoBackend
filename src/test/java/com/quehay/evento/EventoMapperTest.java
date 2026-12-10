package com.quehay.evento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.quehay.categoria.Categoria;

class EventoMapperTest {

	private static final OffsetDateTime AHORA = OffsetDateTime.parse("2026-12-10T12:00:00-03:00");

	private Evento evento() {
		return new Evento("Recital", "recital", OffsetDateTime.parse("2026-12-12T00:30:00Z"),
				mock(Categoria.class), OrigenEvento.ADMIN);
	}

	@Test
	void expresaLasFechasConOffsetDeArgentina() {
		var resumen = EventoMapper.aResumen(evento(), AHORA);

		assertThat(resumen.fechaInicio()).isEqualTo(OffsetDateTime.parse("2026-12-11T21:30:00-03:00"));
		assertThat(resumen.fechaInicio().getOffset()).isEqualTo(ZoneOffset.ofHours(-3));
		assertThat(resumen.fechaFin()).isNull();
	}

	@Test
	void destacadoVencidoNoSeMuestraComoDestacado() {
		var vigente = evento();
		vigente.setDestacado(true);
		var sinVencimiento = evento();
		sinVencimiento.setDestacado(true);
		var vencido = evento();
		vencido.setDestacado(true);
		vencido.setDestacadoHasta(AHORA.minusHours(1));

		assertThat(EventoMapper.aResumen(sinVencimiento, AHORA).destacado()).isTrue();
		vigente.setDestacadoHasta(AHORA.plusDays(1));
		assertThat(EventoMapper.aResumen(vigente, AHORA).destacado()).isTrue();
		assertThat(EventoMapper.aResumen(vencido, AHORA).destacado()).isFalse();
	}

	@Test
	void sinLugarNiOrganizadorDevuelveNull() {
		var detalle = EventoMapper.aDetalle(evento(), AHORA);

		assertThat(detalle.lugar()).isNull();
		assertThat(detalle.organizador()).isNull();
	}
}
