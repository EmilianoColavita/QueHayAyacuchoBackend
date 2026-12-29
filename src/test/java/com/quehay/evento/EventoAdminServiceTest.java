package com.quehay.evento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import com.quehay.categoria.Categoria;
import com.quehay.categoria.CategoriaRepository;
import com.quehay.common.DatosInvalidosException;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.evento.dto.CambioDestacado;
import com.quehay.evento.dto.CambioEstado;
import com.quehay.evento.dto.EventoAdminRequest;
import com.quehay.lugar.LugarRepository;
import com.quehay.media.MediaProperties;
import com.quehay.organizador.Organizador;
import com.quehay.organizador.OrganizadorRepository;
import com.quehay.organizador.OrganizadorService;

class EventoAdminServiceTest {

	/** Jueves 10/12/2026 12:00 en Ayacucho. */
	private static final Instant AHORA = Instant.parse("2026-12-10T15:00:00Z");
	private static final OffsetDateTime SABADO_21 = OffsetDateTime.parse("2026-12-12T21:00:00-03:00");

	private EventoRepository eventos;
	private CategoriaRepository categorias;
	private EventoAdminService service;
	private final Categoria musica = new Categoria("Música", "musica", "music");

	@BeforeEach
	void setUp() {
		eventos = mock(EventoRepository.class);
		categorias = mock(CategoriaRepository.class);
		OrganizadorRepository organizadores = mock(OrganizadorRepository.class);
		service = new EventoAdminService(eventos, categorias, mock(LugarRepository.class),
				new OrganizadorService(organizadores),
				new MediaProperties(Path.of("x"), "https://api.example.com/media", DataSize.ofMegabytes(5)),
				mock(CupoDestacados.class),
				Clock.fixed(AHORA, Fechas.ZONA));

		when(categorias.findBySlug("musica")).thenReturn(Optional.of(musica));
		when(eventos.saveAndFlush(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));
		when(organizadores.save(any(Organizador.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void unEventoDelAdminNacePublicadoSalvoQuePidaOtroEstado() {
		assertThat(service.crear(request("Recital", null)).estado()).isEqualTo(EstadoPublicacion.PUBLICADO);
		assertThat(service.crear(request("Recital", EstadoPublicacion.PENDIENTE)).estado())
				.isEqualTo(EstadoPublicacion.PENDIENTE);
		assertThat(service.crear(request("Recital", null)).origen()).isEqualTo(OrigenEvento.ADMIN);
	}

	@Test
	void editarNoCambiaElSlugNiElOrigenYConEstadoNullLoConserva() {
		Evento e = new Evento("Recital", "recital", SABADO_21, musica, OrigenEvento.FORMULARIO);
		e.setEstado(EstadoPublicacion.PENDIENTE);
		when(eventos.findConRelacionesById(7L)).thenReturn(Optional.of(e));

		var editado = service.actualizar(7L, request("Gran recital", null));

		assertThat(editado.titulo()).isEqualTo("Gran recital");
		assertThat(editado.slug()).isEqualTo("recital");
		assertThat(editado.origen()).isEqualTo(OrigenEvento.FORMULARIO);
		assertThat(editado.estado()).isEqualTo(EstadoPublicacion.PENDIENTE);
	}

	@Test
	void aprobarYRechazar() {
		Evento e = new Evento("Recital", "recital", SABADO_21, musica, OrigenEvento.FORMULARIO);
		when(eventos.findConRelacionesById(7L)).thenReturn(Optional.of(e));

		assertThat(service.cambiarEstado(7L, new CambioEstado(EstadoPublicacion.PUBLICADO)).estado())
				.isEqualTo(EstadoPublicacion.PUBLICADO);
		assertThat(service.cambiarEstado(7L, new CambioEstado(EstadoPublicacion.RECHAZADO)).estado())
				.isEqualTo(EstadoPublicacion.RECHAZADO);
	}

	@Test
	void destacadoSinVencimientoOConVencimientoFuturo() {
		Evento e = new Evento("Recital", "recital", SABADO_21, musica, OrigenEvento.ADMIN);
		when(eventos.findConRelacionesById(7L)).thenReturn(Optional.of(e));

		var sinVencimiento = service.cambiarDestacado(7L, new CambioDestacado(true, null));
		assertThat(sinVencimiento.destacado()).isTrue();
		assertThat(sinVencimiento.destacadoVigente()).isTrue();

		assertThatThrownBy(() -> service.cambiarDestacado(7L,
				new CambioDestacado(true, OffsetDateTime.parse("2026-12-10T11:00:00-03:00"))))
				.isInstanceOfSatisfying(DatosInvalidosException.class,
						ex -> assertThat(ex.getErrores()).containsKey("destacadoHasta"));

		var quitado = service.cambiarDestacado(7L, new CambioDestacado(false, SABADO_21));
		assertThat(quitado.destacado()).isFalse();
		assertThat(quitado.destacadoHasta()).isNull();
	}

	@Test
	void soloAceptaImagenesDeEsteBackend() {
		var conImagenAjena = new EventoAdminRequest("Recital", null, SABADO_21, null, null, null, null, null,
				"https://api.example.com.evil.com/media/x.jpg", "musica", null, null, null, null);

		assertThatThrownBy(() -> service.crear(conImagenAjena))
				.isInstanceOfSatisfying(DatosInvalidosException.class,
						ex -> assertThat(ex.getErrores()).containsKey("imagenUrl"));
	}

	private static EventoAdminRequest request(String titulo, EstadoPublicacion estado) {
		return new EventoAdminRequest(titulo, "desc", SABADO_21, null, false, new BigDecimal("1000"), false, null,
				"https://api.example.com/media/admin/foto.jpg", "musica", null, null, "a@example.com", estado);
	}
}
