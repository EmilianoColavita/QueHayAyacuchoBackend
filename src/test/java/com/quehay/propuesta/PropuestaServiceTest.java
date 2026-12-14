package com.quehay.propuesta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import com.quehay.categoria.Categoria;
import com.quehay.categoria.CategoriaRepository;
import com.quehay.common.DatosInvalidosException;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.evento.Evento;
import com.quehay.evento.EventoRepository;
import com.quehay.evento.OrigenEvento;
import com.quehay.lugar.Lugar;
import com.quehay.lugar.LugarService;
import com.quehay.lugar.dto.PlaceGoogle;
import com.quehay.media.ImagenInvalidaException;
import com.quehay.media.MediaProperties;
import com.quehay.media.StorageService;
import com.quehay.media.TipoImagen;
import com.quehay.media.ValidadorImagen;
import com.quehay.organizador.Organizador;
import com.quehay.organizador.OrganizadorRepository;
import com.quehay.organizador.OrganizadorService;
import com.quehay.propuesta.dto.LugarPropuesto;
import com.quehay.propuesta.dto.OrganizadorPropuesto;
import com.quehay.propuesta.dto.PropuestaEvento;

class PropuestaServiceTest {

	/** Jueves 10/12/2026 12:00 en Ayacucho. */
	private static final Instant AHORA = Instant.parse("2026-12-10T15:00:00Z");
	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2 };

	private EventoRepository eventos;
	private CategoriaRepository categorias;
	private OrganizadorRepository organizadores;
	private LugarService lugarService;
	private StorageService storage;
	private PropuestaService service;

	@BeforeEach
	void setUp() {
		eventos = mock(EventoRepository.class);
		categorias = mock(CategoriaRepository.class);
		organizadores = mock(OrganizadorRepository.class);
		lugarService = mock(LugarService.class);
		storage = mock(StorageService.class);
		var validador = new ValidadorImagen(
				new MediaProperties(java.nio.file.Path.of("x"), "https://x.com/media", DataSize.ofMegabytes(5)));
		service = new PropuestaService(eventos, categorias, new OrganizadorService(organizadores), lugarService, storage, validador,
				Clock.fixed(AHORA, Fechas.ZONA));

		when(categorias.findBySlug("musica")).thenReturn(Optional.of(new Categoria("Música", "musica", "music")));
		when(eventos.save(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));
		when(organizadores.save(any(Organizador.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void creaElEventoPendienteConOrigenFormulario() {
		when(eventos.existsBySlug("pena")).thenReturn(true);

		var respuesta = service.crear(propuesta("Peña", fecha("2026-12-12T21:00:00-03:00"), null, false), null);

		Evento e = eventoGuardado();
		assertThat(e.getEstado()).isEqualTo(EstadoPublicacion.PENDIENTE);
		assertThat(e.getOrigen()).isEqualTo(OrigenEvento.FORMULARIO);
		assertThat(e.getSlug()).isEqualTo("pena-2");
		assertThat(e.getContactoEmail()).isEqualTo("vecina@example.com");
		assertThat(e.getImagenUrl()).isNull();
		assertThat(respuesta.estado()).isEqualTo(EstadoPublicacion.PENDIENTE);
		assertThat(respuesta.mensaje()).isEqualTo(PropuestaService.MENSAJE_OK);
		verifyNoInteractions(storage, lugarService, organizadores);
	}

	@Test
	void horaAConfirmarUsaElDiaEnHoraDeAyacucho() {
		// 01:30 UTC del 13 = 22:30 del 12 en Ayacucho
		service.crear(propuesta("Recital", fecha("2026-12-13T01:30:00Z"), fecha("2026-12-20T00:00:00Z"), true),
				null);

		Evento e = eventoGuardado();
		assertThat(e.isHoraAConfirmar()).isTrue();
		assertThat(e.getFechaInicio()).isEqualTo(fecha("2026-12-12T00:00:00-03:00"));
		assertThat(e.getFechaFin()).isEqualTo(fecha("2026-12-12T23:59:00-03:00"));
	}

	@Test
	void horaAConfirmarDeHoyNoCuentaComoPasado() {
		service.crear(propuesta("Hoy", fecha("2026-12-10T08:00:00-03:00"), null, true), null);

		assertThat(eventoGuardado().getFechaFin()).isEqualTo(fecha("2026-12-10T23:59:00-03:00"));
	}

	@Test
	void rechazaEventosPasadosYFinAnteriorAlInicio() {
		assertThatThrownBy(() -> service.crear(propuesta("Ayer", fecha("2026-12-09T21:00:00-03:00"), null, false),
				null))
				.isInstanceOfSatisfying(DatosInvalidosException.class,
						e -> assertThat(e.getErrores()).containsKey("fechaInicio"));
		assertThatThrownBy(() -> service.crear(propuesta("Al revés", fecha("2026-12-12T21:00:00-03:00"),
				fecha("2026-12-12T20:00:00-03:00"), false), null))
				.isInstanceOfSatisfying(DatosInvalidosException.class,
						e -> assertThat(e.getErrores()).containsKey("fechaFin"));
		verify(eventos, never()).save(any());
	}

	@Test
	void unEventoEnCursoSePuedeProponer() {
		// empezó ayer y termina mañana
		service.crear(propuesta("Feria", fecha("2026-12-09T10:00:00-03:00"), fecha("2026-12-11T20:00:00-03:00"),
				false), null);

		verify(eventos).save(any());
	}

	@Test
	void categoriaInexistente() {
		var datos = new PropuestaEvento("X", null, fecha("2026-12-12T21:00:00-03:00"), null, null, null, null, null,
				"no-existe", null, null, "a@example.com");

		assertThatThrownBy(() -> service.crear(datos, null))
				.isInstanceOfSatisfying(DatosInvalidosException.class,
						e -> assertThat(e.getErrores()).containsEntry("categoria", "La categoría 'no-existe' no existe"));
	}

	@Test
	void tituloSinLetrasNiNumerosEsInvalido() {
		assertThatThrownBy(() -> service.crear(propuesta("¡¡!!", fecha("2026-12-12T21:00:00-03:00"), null, false),
				null))
				.isInstanceOfSatisfying(DatosInvalidosException.class,
						e -> assertThat(e.getErrores()).containsKey("titulo"));
	}

	@Test
	void gratisDescartaElPrecioYNormalizaInstagram() {
		var datos = new PropuestaEvento("Gratis", "  ", fecha("2026-12-12T21:00:00-03:00"), null, null,
				new BigDecimal("100"), true, " ", "musica", null,
				new OrganizadorPropuesto(" Club ", "@ClubAyacucho"), "a@example.com");

		service.crear(datos, null);

		Evento e = eventoGuardado();
		assertThat(e.getPrecio()).isNull();
		assertThat(e.isGratis()).isTrue();
		assertThat(e.getDescripcion()).isNull();
		assertThat(e.getLinkEntradas()).isNull();
		assertThat(e.getOrganizador().getNombre()).isEqualTo("Club");
		assertThat(e.getOrganizador().getInstagram()).isEqualTo("clubayacucho");
	}

	@Test
	void delegaElLugarConElPlaceDeGoogle() {
		Lugar existente = mock(Lugar.class);
		when(lugarService.obtenerOCrearDesdeGoogle(any())).thenReturn(existente);
		var lugar = new LugarPropuesto("ChIJ123", "Teatro", "Alem 1050", -37.1, -58.4, "https://maps.google.com/?cid=1");
		var datos = new PropuestaEvento("Obra", null, fecha("2026-12-12T21:00:00-03:00"), null, null, null, null,
				null, "musica", lugar, null, "a@example.com");

		service.crear(datos, null);

		ArgumentCaptor<PlaceGoogle> place = ArgumentCaptor.forClass(PlaceGoogle.class);
		verify(lugarService).obtenerOCrearDesdeGoogle(place.capture());
		assertThat(place.getValue().googlePlaceId()).isEqualTo("ChIJ123");
		assertThat(eventoGuardado().getLugar()).isSameAs(existente);
	}

	@Test
	void guardaLaImagenValidadaYUsaSuUrl() {
		when(storage.guardar(eq("eventos"), any(), eq(TipoImagen.PNG)))
				.thenReturn(new StorageService.ArchivoGuardado("eventos/abc.png", "https://x.com/media/eventos/abc.png"));

		var respuesta = service.crear(propuesta("Con foto", fecha("2026-12-12T21:00:00-03:00"), null, false),
				new MockMultipartFile("imagen", "../../etc/passwd", "image/png", PNG));

		assertThat(respuesta.imagenUrl()).isEqualTo("https://x.com/media/eventos/abc.png");
		assertThat(eventoGuardado().getImagenUrl()).isEqualTo("https://x.com/media/eventos/abc.png");
	}

	@Test
	void imagenInvalidaNoGuardaNada() {
		var imagen = new MockMultipartFile("imagen", "a.png", "image/png", "texto".getBytes());

		assertThatThrownBy(() -> service.crear(propuesta("X", fecha("2026-12-12T21:00:00-03:00"), null, false),
				imagen))
				.isInstanceOf(ImagenInvalidaException.class);
		verify(storage, never()).guardar(anyString(), any(), any());
		verify(eventos, never()).save(any());
	}

	@Test
	void imagenVaciaSeTrataComoSinImagen() {
		service.crear(propuesta("X", fecha("2026-12-12T21:00:00-03:00"), null, false),
				new MockMultipartFile("imagen", "", "application/octet-stream", new byte[0]));

		assertThat(eventoGuardado().getImagenUrl()).isNull();
		verifyNoInteractions(storage);
	}

	private Evento eventoGuardado() {
		ArgumentCaptor<Evento> captor = ArgumentCaptor.forClass(Evento.class);
		verify(eventos).save(captor.capture());
		return captor.getValue();
	}

	private static PropuestaEvento propuesta(String titulo, OffsetDateTime inicio, OffsetDateTime fin,
			boolean horaAConfirmar) {
		return new PropuestaEvento(titulo, "Descripción", inicio, fin, horaAConfirmar, new BigDecimal("1500"),
				false, "https://entradas.example.com", "musica", null, null, "vecina@example.com");
	}

	private static OffsetDateTime fecha(String iso) {
		return OffsetDateTime.parse(iso);
	}
}
