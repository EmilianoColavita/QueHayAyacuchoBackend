package com.quehay.evento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import com.quehay.common.DatosInvalidosException;

class RangoFechasTest {

	@Test
	void conHoraAConfirmarGuardaElDiaCompletoEnHoraDeAyacucho() {
		// 01:30 UTC del 20 = 22:30 del 19 en Ayacucho
		RangoFechas r = RangoFechas.de(OffsetDateTime.parse("2026-12-20T01:30:00Z"),
				OffsetDateTime.parse("2026-12-25T00:00:00Z"), true);

		assertThat(r.inicio()).isEqualTo(OffsetDateTime.parse("2026-12-19T00:00:00-03:00"));
		assertThat(r.fin()).isEqualTo(OffsetDateTime.parse("2026-12-19T23:59:00-03:00"));
	}

	@Test
	void sinHoraAConfirmarUsaLasFechasTalCual() {
		var inicio = OffsetDateTime.parse("2026-12-19T21:00:00-03:00");
		RangoFechas r = RangoFechas.de(inicio, null, false);

		assertThat(r.inicio()).isEqualTo(inicio);
		assertThat(r.fin()).isNull();
		assertThat(r.terminaEn()).isEqualTo(inicio);
	}

	@Test
	void elFinNoPuedeSerAnteriorAlInicio() {
		assertThatThrownBy(() -> RangoFechas.de(OffsetDateTime.parse("2026-12-19T21:00:00-03:00"),
				OffsetDateTime.parse("2026-12-19T20:00:00-03:00"), false))
				.isInstanceOfSatisfying(DatosInvalidosException.class,
						e -> assertThat(e.getErrores()).containsKey("fechaFin"));
	}
}
