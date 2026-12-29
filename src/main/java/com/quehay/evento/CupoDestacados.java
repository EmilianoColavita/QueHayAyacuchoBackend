package com.quehay.evento;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Component;

import com.quehay.common.ConflictoException;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.publicidad.PreciosPublicidadService;

import lombok.RequiredArgsConstructor;

/**
 * Cupo de eventos destacados por día (cupoDestacadosPorDia de los precios de publicidad). Los días de un
 * evento siguen la regla de días de la agenda: hasta 24 h es solo el día de fechaInicio; más de 24 h, todos
 * los días que abarca. Cuentan los otros eventos con destacado vigente que no están rechazados.
 */
@Component
@RequiredArgsConstructor
class CupoDestacados {

	private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final EventoRepository eventos;
	private final PreciosPublicidadService precios;

	/** @throws ConflictoException (409) si algún día del evento ya tiene el cupo completo */
	void verificar(Evento evento, OffsetDateTime ahora) {
		// bloquea la fila de precios: dos PATCH simultáneos se cuentan uno después del otro
		int cupo = precios.cupoDestacadosPorDiaBloqueando();
		Dias dias = Dias.de(evento);
		List<Dias> otros = eventos
				.findDestacadosVigentesDesde(evento.getId(), EstadoPublicacion.RECHAZADO, ahora,
						dias.primero().atStartOfDay(Fechas.ZONA).toOffsetDateTime())
				.stream().map(Dias::de).toList();
		for (LocalDate dia = dias.primero(); !dia.isAfter(dias.ultimo()); dia = dia.plusDays(1)) {
			LocalDate d = dia;
			long ocupados = otros.stream().filter(o -> o.incluye(d)).count();
			if (ocupados >= cupo) {
				throw new ConflictoException("destacado",
						"Ya hay %d evento%s destacado%s el %s (cupo por día: %d)".formatted(ocupados,
								ocupados == 1 ? "" : "s", ocupados == 1 ? "" : "s", DIA.format(d), cupo));
			}
		}
	}

	/** Días de la agenda en que aparece un evento (hora de Ayacucho). */
	record Dias(LocalDate primero, LocalDate ultimo) {

		static Dias de(Evento e) {
			LocalDate inicio = e.getFechaInicio().atZoneSameInstant(Fechas.ZONA).toLocalDate();
			boolean multiDia = e.getFechaFin() != null
					&& Duration.between(e.getFechaInicio(), e.getFechaFin()).compareTo(Duration.ofHours(24)) > 0;
			LocalDate fin = multiDia ? e.getFechaFin().atZoneSameInstant(Fechas.ZONA).toLocalDate() : inicio;
			return new Dias(inicio, fin);
		}

		boolean incluye(LocalDate dia) {
			return !dia.isBefore(primero) && !dia.isAfter(ultimo);
		}
	}
}
