package com.quehay.evento;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

import com.quehay.common.DatosInvalidosException;
import com.quehay.common.Fechas;

/**
 * Inicio y fin con que se guarda un evento (RN-QH-004). Con hora a confirmar se guarda el día completo
 * (00:00 a 23:59, hora de Ayacucho) para que el evento no "termine" a las 00:00 y desaparezca de los
 * listados; si no, se toman las fechas tal cual, exigiendo fin >= inicio.
 */
public record RangoFechas(OffsetDateTime inicio, OffsetDateTime fin) {

	static final LocalTime FIN_DEL_DIA = LocalTime.of(23, 59);

	public static RangoFechas de(OffsetDateTime fechaInicio, OffsetDateTime fechaFin, boolean horaAConfirmar) {
		if (horaAConfirmar) {
			LocalDate dia = fechaInicio.atZoneSameInstant(Fechas.ZONA).toLocalDate();
			return new RangoFechas(dia.atStartOfDay(Fechas.ZONA).toOffsetDateTime(),
					dia.atTime(FIN_DEL_DIA).atZone(Fechas.ZONA).toOffsetDateTime());
		}
		if (fechaFin != null && fechaFin.isBefore(fechaInicio)) {
			throw new DatosInvalidosException("fechaFin", "La fecha de fin no puede ser anterior a la de inicio");
		}
		return new RangoFechas(fechaInicio, fechaFin);
	}

	/** Instante en que el evento termina: el fin o, si no tiene, el inicio. */
	public OffsetDateTime terminaEn() {
		return fin != null ? fin : inicio;
	}
}
