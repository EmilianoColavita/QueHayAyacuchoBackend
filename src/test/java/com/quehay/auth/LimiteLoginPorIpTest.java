package com.quehay.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import com.quehay.common.DemasiadasSolicitudesException;

class LimiteLoginPorIpTest {

	private final Reloj reloj = new Reloj(Instant.parse("2026-12-10T15:00:00Z"));
	private final LimiteLoginPorIp limite = new LimiteLoginPorIp(new LoginProperties(3, Duration.ofMinutes(15)), reloj);

	@Test
	void bloqueaAlLlegarAlLimiteDeFallosHastaQueVenceElMasViejo() {
		limite.registrarFallo("1.1.1.1");
		reloj.avanzar(Duration.ofMinutes(5));
		limite.registrarFallo("1.1.1.1");
		limite.registrarFallo("1.1.1.1");

		assertThatThrownBy(() -> limite.verificar("1.1.1.1"))
				.isInstanceOfSatisfying(DemasiadasSolicitudesException.class,
						e -> assertThat(e.getSegundosDeEspera()).isEqualTo(10 * 60 + 1));
		assertThatCode(() -> limite.verificar("2.2.2.2")).doesNotThrowAnyException();

		reloj.avanzar(Duration.ofMinutes(10));
		assertThatCode(() -> limite.verificar("1.1.1.1")).doesNotThrowAnyException();
	}

	@Test
	void unLoginCorrectoBorraLosFallos() {
		limite.registrarFallo("1.1.1.1");
		limite.registrarFallo("1.1.1.1");
		limite.registrarExito("1.1.1.1");
		limite.registrarFallo("1.1.1.1");
		limite.registrarFallo("1.1.1.1");

		assertThatCode(() -> limite.verificar("1.1.1.1")).doesNotThrowAnyException();
	}

	@Test
	void validaLaConfiguracion() {
		assertThatThrownBy(() -> new LoginProperties(0, Duration.ofMinutes(1)))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new LoginProperties(3, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
		assertThat(new LoginProperties(null, null)).isEqualTo(new LoginProperties(10, Duration.ofMinutes(15)));
	}

	static final class Reloj extends Clock {
		private Instant ahora;

		Reloj(Instant ahora) {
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
