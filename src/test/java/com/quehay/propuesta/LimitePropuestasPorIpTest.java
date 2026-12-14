package com.quehay.propuesta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

class LimitePropuestasPorIpTest {

	private final RelojMovible reloj = new RelojMovible(Instant.parse("2026-12-10T15:00:00Z"));
	private final LimitePropuestasPorIp limite = new LimitePropuestasPorIp(
			new PropuestasProperties(3, Duration.ofHours(1)), reloj);

	@Test
	void permiteHastaElLimiteYDespuesRechazaConElTiempoDeEspera() {
		limite.consumir("1.1.1.1");
		reloj.avanzar(Duration.ofMinutes(10));
		limite.consumir("1.1.1.1");
		limite.consumir("1.1.1.1");

		assertThatThrownBy(() -> limite.consumir("1.1.1.1"))
				.isInstanceOfSatisfying(LimitePropuestasExcedidoException.class, e -> {
					// el primer envío vence en 50 minutos
					assertThat(e.getSegundosDeEspera()).isEqualTo(50 * 60);
					assertThat(e.getMessage())
							.isEqualTo("Llegaste al límite de 3 propuestas por hora. Probá de nuevo en 50 minutos.");
				});
		assertThatCode(() -> limite.consumir("2.2.2.2")).doesNotThrowAnyException();
	}

	@Test
	void laVentanaEsDeslizante() {
		limite.consumir("1.1.1.1");
		reloj.avanzar(Duration.ofMinutes(30));
		limite.consumir("1.1.1.1");
		limite.consumir("1.1.1.1");

		reloj.avanzar(Duration.ofMinutes(30)); // vence el primero
		assertThatCode(() -> limite.consumir("1.1.1.1")).doesNotThrowAnyException();
		assertThatThrownBy(() -> limite.consumir("1.1.1.1"))
				.isInstanceOf(LimitePropuestasExcedidoException.class);
	}

	@Test
	void devolverLiberaElCupo() {
		limite.consumir("1.1.1.1");
		limite.consumir("1.1.1.1");
		Instant tercero = limite.consumir("1.1.1.1");

		limite.devolver("1.1.1.1", tercero);

		assertThatCode(() -> limite.consumir("1.1.1.1")).doesNotThrowAnyException();
	}

	@Test
	void describeLaEspera() {
		assertThat(LimitePropuestasExcedidoException.describir(Duration.ofSeconds(5))).isEqualTo("1 minuto");
		assertThat(LimitePropuestasExcedidoException.describir(Duration.ofMinutes(59).plusSeconds(1)))
				.isEqualTo("1 hora");
		assertThat(LimitePropuestasExcedidoException.describir(Duration.ofMinutes(90))).isEqualTo("1 hora y 30 minutos");
		assertThat(LimitePropuestasExcedidoException.describir(Duration.ofHours(2))).isEqualTo("2 horas");
		assertThat(new LimitePropuestasExcedidoException(10, Duration.ofMinutes(30), Duration.ofMinutes(5))
				.getMessage()).isEqualTo("Llegaste al límite de 10 propuestas cada 30 minutos. Probá de nuevo en 5 minutos.");
	}

	@Test
	void configuracionInvalidaFalla() {
		assertThatThrownBy(() -> new PropuestasProperties(0, Duration.ofHours(1)))
				.isInstanceOf(IllegalArgumentException.class);
		assertThat(new PropuestasProperties(null, null))
				.isEqualTo(new PropuestasProperties(5, Duration.ofHours(1)));
	}

	static final class RelojMovible extends Clock {

		private Instant ahora;

		RelojMovible(Instant ahora) {
			this.ahora = ahora;
		}

		void avanzar(Duration d) {
			ahora = ahora.plus(d);
		}

		@Override
		public ZoneId getZone() {
			return ZoneId.of("UTC");
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return ahora;
		}
	}
}
