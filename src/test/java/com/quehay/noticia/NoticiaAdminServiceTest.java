package com.quehay.noticia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.media.MediaProperties;
import com.quehay.noticia.dto.CambioEstadoNoticia;
import com.quehay.noticia.dto.NoticiaAdminRequest;

class NoticiaAdminServiceTest {

	private static final Instant AHORA = Instant.parse("2026-12-10T15:00:00Z");
	private static final OffsetDateTime AYER = OffsetDateTime.parse("2026-12-09T10:00:00-03:00");

	private NoticiaRepository noticias;
	private NoticiaAdminService service;

	@BeforeEach
	void setUp() {
		noticias = mock(NoticiaRepository.class);
		service = new NoticiaAdminService(noticias,
				new MediaProperties(Path.of("x"), "https://api.example.com/media", DataSize.ofMegabytes(5)),
				Clock.fixed(AHORA, Fechas.ZONA));
		when(noticias.saveAndFlush(any(Noticia.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void unaNoticiaNacePublicadaConFechaDeAhoraSalvoQuePidaOtroEstado() {
		var publicada = service.crear(request("Nota", null, null));
		assertThat(publicada.estado()).isEqualTo(EstadoPublicacion.PUBLICADO);
		assertThat(publicada.publicadaEn().toInstant()).isEqualTo(AHORA);
		assertThat(publicada.visible()).isTrue();

		var borrador = service.crear(request("Nota", null, EstadoPublicacion.PENDIENTE));
		assertThat(borrador.estado()).isEqualTo(EstadoPublicacion.PENDIENTE);
		assertThat(borrador.publicadaEn()).isNull();
		assertThat(borrador.visible()).isFalse();
	}

	@Test
	void editarSinFechaConservaLaDePublicacionOriginal() {
		Noticia n = new Noticia("Nota", "nota");
		n.setEstado(EstadoPublicacion.PUBLICADO);
		n.setPublicadaEn(AYER);
		when(noticias.findById(3L)).thenReturn(Optional.of(n));

		var editada = service.actualizar(3L, request("Nota editada", null, null));

		assertThat(editada.publicadaEn().toInstant()).isEqualTo(AYER.toInstant());
		assertThat(editada.slug()).isEqualTo("nota");
	}

	@Test
	void publicarUnBorradorLePoneFechaYDespublicarLaConserva() {
		Noticia n = new Noticia("Nota", "nota");
		when(noticias.findById(3L)).thenReturn(Optional.of(n));

		var publicada = service.cambiarEstado(3L, new CambioEstadoNoticia(EstadoPublicacion.PUBLICADO));
		assertThat(publicada.publicadaEn().toInstant()).isEqualTo(AHORA);

		var oculta = service.cambiarEstado(3L, new CambioEstadoNoticia(EstadoPublicacion.RECHAZADO));
		assertThat(oculta.publicadaEn().toInstant()).isEqualTo(AHORA);
		assertThat(oculta.visible()).isFalse();
	}

	private static NoticiaAdminRequest request(String titulo, OffsetDateTime publicadaEn, EstadoPublicacion estado) {
		return new NoticiaAdminRequest(titulo, "Resumen", "Contenido", null, publicadaEn, estado);
	}
}
