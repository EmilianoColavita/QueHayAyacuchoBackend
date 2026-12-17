package com.quehay;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.auth.Rol;
import com.quehay.auth.TokenService;
import com.quehay.auth.Usuario;
import com.quehay.auth.UsuarioRepository;
import com.quehay.categoria.CategoriaRepository;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.common.Slugs;
import com.quehay.evento.Evento;
import com.quehay.evento.EventoRepository;
import com.quehay.evento.OrigenEvento;
import com.quehay.lugar.Lugar;
import com.quehay.lugar.LugarRepository;
import com.quehay.noticia.Noticia;
import com.quehay.noticia.NoticiaRepository;
import com.quehay.organizador.Organizador;
import com.quehay.organizador.OrganizadorRepository;

/**
 * Base de los tests de integración: Postgres real (Testcontainers), migraciones de Flyway
 * y MockMvc. Cada test corre en una transacción que se descarta al final.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
public abstract class IntegracionTest {

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected CategoriaRepository categorias;

	@Autowired
	protected LugarRepository lugares;

	@Autowired
	protected EventoRepository eventos;

	@Autowired
	protected NoticiaRepository noticias;

	@Autowired
	protected OrganizadorRepository organizadores;

	@Autowired
	protected UsuarioRepository usuarios;

	@Autowired
	protected PasswordEncoder passwordEncoder;

	@Autowired
	private TokenService tokenService;

	/** Contraseña de los admins que crean los tests. */
	protected static final String PASSWORD_ADMIN = "clave-de-test-segura";

	protected Usuario admin(String email) {
		return usuarios.save(new Usuario(email, passwordEncoder.encode(PASSWORD_ADMIN), Rol.ADMIN));
	}

	/** Header Authorization con un JWT válido de un admin. */
	protected String bearerAdmin() {
		return "Bearer " + tokenService.emitir(admin("admin-test@example.com"));
	}

	protected static OffsetDateTime ahora() {
		return OffsetDateTime.now(Fechas.ZONA);
	}

	/** Día de hoy + n, a la hora indicada (hora de Ayacucho). */
	protected static OffsetDateTime dia(int diasDesdeHoy, int hora) {
		return LocalDate.now(Fechas.ZONA).plusDays(diasDesdeHoy).atTime(LocalTime.of(hora, 0))
				.atZone(Fechas.ZONA).toOffsetDateTime();
	}

	protected Lugar lugar(String nombre) {
		Lugar l = new Lugar(nombre, Slugs.slugify(nombre));
		l.setDireccion("Calle Falsa 123, Ayacucho");
		l.setLatitud(-37.15);
		l.setLongitud(-58.48);
		l.setGooglePlaceId("place-" + Slugs.slugify(nombre));
		l.setGoogleMapsUrl("https://maps.google.com/?q=" + Slugs.slugify(nombre));
		return lugares.save(l);
	}

	protected Organizador organizador(String nombre, String instagram) {
		Organizador o = new Organizador(nombre);
		o.setInstagram(instagram);
		o.setEmail("privado@example.com");
		return organizadores.save(o);
	}

	protected Evento publicado(String titulo, OffsetDateTime inicio, String categoria, Lugar lugar) {
		return evento(titulo, inicio, categoria, lugar, EstadoPublicacion.PUBLICADO);
	}

	protected Evento evento(String titulo, OffsetDateTime inicio, String categoria, Lugar lugar,
			EstadoPublicacion estado) {
		Evento e = new Evento(titulo, Slugs.slugify(titulo), inicio,
				categorias.findBySlug(categoria).orElseThrow(), OrigenEvento.ADMIN);
		e.setLugar(lugar);
		e.setEstado(estado);
		e.setPrecio(new BigDecimal("1500.00"));
		e.setContactoEmail("contacto-privado@example.com");
		return eventos.save(e);
	}

	protected Noticia noticia(String titulo, OffsetDateTime publicadaEn, EstadoPublicacion estado) {
		Noticia n = new Noticia(titulo, Slugs.slugify(titulo));
		n.setResumen("Resumen de " + titulo);
		n.setContenido("Contenido de " + titulo);
		n.setPublicadaEn(publicadaEn);
		n.setEstado(estado);
		return noticias.save(n);
	}
}
