package com.quehay.evento;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;

/** Verifica migraciones + mapeo JPA contra un Postgres real (Testcontainers). */
class PersistenciaTests extends IntegracionTest {

	@Test
	void lasCategoriasBaseEstanCargadas() {
		assertThat(categorias.findAllByOrderByNombreAsc())
				.extracting(c -> c.getSlug())
				.containsExactlyInAnyOrder("musica", "teatro", "ferias", "deportes", "infantil", "gastronomia");
	}

	@Test
	void guardaUnEventoConValoresPorDefecto() {
		var musica = categorias.findBySlug("musica").orElseThrow();
		var evento = new Evento("Recital", "recital", OffsetDateTime.parse("2026-12-20T21:00:00-03:00"),
				musica, OrigenEvento.ADMIN);

		var guardado = eventos.saveAndFlush(evento);

		assertThat(guardado.getId()).isNotNull();
		assertThat(guardado.getEstado()).isEqualTo(EstadoPublicacion.PENDIENTE);
		assertThat(guardado.getCreadoEn()).isNotNull();
		assertThat(eventos.findBySlug("recital")).isPresent();
		assertThat(guardado.getFechaInicio().toInstant())
				.isEqualTo(OffsetDateTime.parse("2026-12-21T00:00:00Z").toInstant());
	}
}
