package com.quehay.propuesta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.quehay.IntegracionTest;
import com.quehay.common.EstadoPublicacion;
import com.quehay.common.Fechas;
import com.quehay.evento.Evento;
import com.quehay.evento.OrigenEvento;

class PropuestaControllerTests extends IntegracionTest {

	private static final String URL = "/api/v1/eventos/propuestas";

	@Autowired
	private LimitePropuestasPorIp limite;

	@BeforeEach
	void reiniciarLimite() {
		limite.reiniciar();
	}

	// ---------- casos felices ----------

	@Test
	void creaLaPropuestaPendienteConImagen() throws Exception {
		byte[] png = png();

		proponer(datos("Peña en el club"), new MockMultipartFile("imagen", "foto.png", "image/png", png))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.titulo").value("Peña en el club"))
				.andExpect(jsonPath("$.estado").value("PENDIENTE"))
				.andExpect(jsonPath("$.imagenUrl",
						matchesPattern("^http://localhost:8080/media/eventos/[0-9a-f-]{36}\\.png$")))
				.andExpect(jsonPath("$.mensaje").isNotEmpty())
				.andExpect(jsonPath("$", not(hasKey("contactoEmail"))))
				.andExpect(jsonPath("$", not(hasKey("slug"))));

		Evento e = unicoEvento();
		assertThat(e.getEstado()).isEqualTo(EstadoPublicacion.PENDIENTE);
		assertThat(e.getOrigen()).isEqualTo(OrigenEvento.FORMULARIO);
		assertThat(e.getSlug()).isEqualTo("pena-en-el-club");
		assertThat(e.getContactoEmail()).isEqualTo("vecina@example.com");
		assertThat(e.isDestacado()).isFalse();
		assertThat(e.getCategoria().getSlug()).isEqualTo("musica");

		// La imagen se sirve en /media/... con el mismo contenido (la URL es absoluta: se pide el path)
		String path = e.getImagenUrl().replace("http://localhost:8080", "");
		mvc.perform(get(path))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Type", startsWith("image/png")))
				.andExpect(content().bytes(png));
	}

	@Test
	void laImagenEsOpcional() throws Exception {
		proponer(datos("Sin foto"), null)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.imagenUrl").isEmpty());

		assertThat(unicoEvento().getImagenUrl()).isNull();
	}

	@Test
	void aceptaJpgYWebpDetectandoElTipoPorContenido() throws Exception {
		// El nombre y el Content-Type mienten: se usa el formato real
		proponer(datos("Con jpg"), new MockMultipartFile("imagen", "foto.png", "image/png", jpg()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.imagenUrl", matchesPattern(".*\\.jpg$")));
		proponer(datos("Con webp"), new MockMultipartFile("imagen", "foto", "application/octet-stream", webp()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.imagenUrl", matchesPattern(".*\\.webp$")));
	}

	@Test
	void guardaTodosLosDatosNormalizados() throws Exception {
		String json = """
				{
				  "titulo": "  Feria de artesanos  ",
				  "descripcion": "Puestos y música",
				  "fechaInicio": "%s",
				  "fechaFin": "%s",
				  "precio": 2500.50,
				  "gratis": false,
				  "linkEntradas": "https://entradas.example.com/feria",
				  "categoria": "ferias",
				  "organizador": { "nombre": "Feria de Productores", "instagram": "https://www.instagram.com/FeriaProductores/?igsh=abc" },
				  "contactoEmail": "feria@example.com"
				}
				""".formatted(dia(2, 10), dia(4, 20));

		proponer(json, null).andExpect(status().isCreated());

		Evento e = unicoEvento();
		assertThat(e.getTitulo()).isEqualTo("Feria de artesanos");
		assertThat(e.getFechaInicio()).isEqualTo(dia(2, 10));
		assertThat(e.getFechaFin()).isEqualTo(dia(4, 20));
		assertThat(e.getPrecio()).isEqualByComparingTo("2500.50");
		assertThat(e.getLinkEntradas()).isEqualTo("https://entradas.example.com/feria");
		assertThat(e.getOrganizador().getNombre()).isEqualTo("Feria de Productores");
		assertThat(e.getOrganizador().getInstagram()).isEqualTo("feriaproductores");
		assertThat(e.getLugar()).isNull();
	}

	@Test
	void horaAConfirmarGuardaElDiaCompleto() throws Exception {
		String json = """
				{ "titulo": "Recital", "fechaInicio": "%s", "horaAConfirmar": true,
				  "categoria": "musica", "contactoEmail": "a@example.com" }
				""".formatted(dia(3, 21));

		proponer(json, null).andExpect(status().isCreated());

		Evento e = unicoEvento();
		assertThat(e.isHoraAConfirmar()).isTrue();
		var inicio = e.getFechaInicio().atZoneSameInstant(Fechas.ZONA);
		var fin = e.getFechaFin().atZoneSameInstant(Fechas.ZONA);
		assertThat(inicio.toLocalTime()).isEqualTo(LocalTime.MIDNIGHT);
		assertThat(fin.toLocalTime()).isEqualTo(LocalTime.of(23, 59));
		assertThat(inicio.toLocalDate()).isEqualTo(dia(3, 21).toLocalDate()).isEqualTo(fin.toLocalDate());
	}

	@Test
	void gratisDescartaElPrecio() throws Exception {
		String json = """
				{ "titulo": "Gratis", "fechaInicio": "%s", "gratis": true, "precio": 1000,
				  "categoria": "musica", "contactoEmail": "a@example.com" }
				""".formatted(dia(3, 21));

		proponer(json, null).andExpect(status().isCreated());

		Evento e = unicoEvento();
		assertThat(e.isGratis()).isTrue();
		assertThat(e.getPrecio()).isNull();
	}

	@Test
	void ignoraCamposQueFijaElBackend() throws Exception {
		String json = """
				{ "titulo": "Colado", "fechaInicio": "%s", "categoria": "musica", "contactoEmail": "a@example.com",
				  "estado": "PUBLICADO", "destacado": true, "origen": "ADMIN", "imagenUrl": "https://malo.example.com/x.png" }
				""".formatted(dia(3, 21));

		proponer(json, null).andExpect(status().isCreated());

		Evento e = unicoEvento();
		assertThat(e.getEstado()).isEqualTo(EstadoPublicacion.PENDIENTE);
		assertThat(e.isDestacado()).isFalse();
		assertThat(e.getOrigen()).isEqualTo(OrigenEvento.FORMULARIO);
		assertThat(e.getImagenUrl()).isNull();
	}

	@Test
	void slugUnicoSiElTituloSeRepite() throws Exception {
		publicado("Peña en el club", dia(1, 21), "musica", null);

		proponer(datos("Peña en el club"), null).andExpect(status().isCreated());

		assertThat(eventos.findBySlug("pena-en-el-club-2")).isPresent();
	}

	// ---------- lugar desde Google Maps ----------

	@Test
	void reutilizaElLugarSiYaExisteElPlaceId() throws Exception {
		var teatro = lugar("Teatro Español"); // googlePlaceId = place-teatro-espanol
		long lugaresAntes = lugares.count();

		proponer(datosConLugar("Obra", "place-teatro-espanol", "Otro nombre que manda Google"), null)
				.andExpect(status().isCreated());

		Evento e = unicoEvento();
		assertThat(e.getLugar().getId()).isEqualTo(teatro.getId());
		assertThat(e.getLugar().getNombre()).isEqualTo("Teatro Español");
		assertThat(lugares.count()).isEqualTo(lugaresAntes);
	}

	@Test
	void creaElLugarSiElPlaceIdEsNuevo() throws Exception {
		proponer(datosConLugar("Obra", "ChIJnuevo123", "Club Atlético Ayacucho"), null)
				.andExpect(status().isCreated());

		var lugar = lugares.findByGooglePlaceId("ChIJnuevo123").orElseThrow();
		assertThat(lugar.getNombre()).isEqualTo("Club Atlético Ayacucho");
		assertThat(lugar.getSlug()).isEqualTo("club-atletico-ayacucho");
		assertThat(lugar.getDireccion()).isEqualTo("Calle 1, Ayacucho");
		assertThat(lugar.getLatitud()).isEqualTo(-37.15);
		assertThat(lugar.getGoogleMapsUrl()).isEqualTo("https://maps.google.com/?cid=1");
		assertThat(unicoEvento().getLugar().getId()).isEqualTo(lugar.getId());
	}

	// ---------- organizador reutilizable ----------

	@Test
	void reutilizaElOrganizadorPorInstagram() throws Exception {
		var marca = organizador("Marca Local", "marcalocal");
		long antes = organizadores.count();

		proponer(datosConOrganizador("Evento 1", "Marca Local", "@MarcaLocal", "x@example.com"), null)
				.andExpect(status().isCreated());
		proponer(datosConOrganizador("Evento 2", "Otro nombre", "https://www.instagram.com/marcalocal/", "y@example.com"), null)
				.andExpect(status().isCreated());

		assertThat(organizadores.count()).isEqualTo(antes);
		assertThat(eventos.findAll()).allSatisfy(e -> assertThat(e.getOrganizador().getId()).isEqualTo(marca.getId()));
	}

	@Test
	void reutilizaElOrganizadorPorEmailYNombre() throws Exception {
		var pena = organizador("Peña Los Amigos", null); // email privado@example.com
		long antes = organizadores.count();

		proponer(datosConOrganizador("Peña de enero", "  pena   los AMIGOS ", null, "Privado@Example.com"), null)
				.andExpect(status().isCreated());

		assertThat(organizadores.count()).isEqualTo(antes);
		assertThat(unicoEvento().getOrganizador().getId()).isEqualTo(pena.getId());
	}

	@Test
	void mismoEmailConOtroNombreCreaOtroOrganizador() throws Exception {
		var pena = organizador("Peña Los Amigos", null);

		proponer(datosConOrganizador("Feria", "Feria del Sur", null, "privado@example.com"), null)
				.andExpect(status().isCreated());

		var nuevo = unicoEvento().getOrganizador();
		assertThat(nuevo.getId()).isNotEqualTo(pena.getId());
		assertThat(nuevo.getNombre()).isEqualTo("Feria del Sur");
		assertThat(nuevo.getEmail()).isEqualTo("privado@example.com");
	}

	@Test
	void alReutilizarNoPisaLosDatosDelOrganizador() throws Exception {
		var marca = organizador("Marca Local", "marcalocal");
		marca.setTelefono("2296 000000");

		proponer(datosConOrganizador("Evento", "Nombre Trucho", "MarcaLocal", "trucho@example.com"), null)
				.andExpect(status().isCreated());

		var o = organizadores.findById(marca.getId()).orElseThrow();
		assertThat(o.getNombre()).isEqualTo("Marca Local");
		assertThat(o.getEmail()).isEqualTo("privado@example.com");
		assertThat(o.getTelefono()).isEqualTo("2296 000000");
		assertThat(o.getInstagram()).isEqualTo("marcalocal");
		// el contacto enviado queda en el evento, para la moderación
		assertThat(unicoEvento().getContactoEmail()).isEqualTo("trucho@example.com");
	}

	// ---------- no se publica ----------

	@Test
	void laPropuestaNoApareceEnLaApiPublica() throws Exception {
		proponer(datosConLugar("Propuesta secreta", "ChIJsecreto", "Lugar secreto"), null)
				.andExpect(status().isCreated());

		mvc.perform(get("/api/v1/eventos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
		mvc.perform(get("/api/v1/eventos").param("q", "secreta"))
				.andExpect(jsonPath("$.totalElements").value(0));
		mvc.perform(get("/api/v1/eventos/propuesta-secreta"))
				.andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/lugares"))
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get("/api/v1/lugares/lugar-secreto"))
				.andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/sitemap"))
				.andExpect(jsonPath("$.eventos.length()").value(0))
				.andExpect(jsonPath("$.lugares.length()").value(0));
	}

	// ---------- errores de imagen ----------

	@Test
	void imagenDeMasDe5MbDa413() throws Exception {
		byte[] grande = Arrays.copyOf(png(), 5 * 1024 * 1024 + 1);

		proponer(datos("Grande"), new MockMultipartFile("imagen", "foto.png", "image/png", grande))
				.andExpect(status().isContentTooLarge())
				.andExpect(jsonPath("$.errores.imagen").value("La imagen no puede superar los 5 MB"));

		assertThat(eventos.count()).isZero();
	}

	@Test
	void archivoQueNoEsImagenDa400AunqueDigaSerJpg() throws Exception {
		byte[] script = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);

		proponer(datos("Trucho"), new MockMultipartFile("imagen", "foto.jpg", "image/jpeg", script))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.imagen").value("La imagen tiene que ser JPG, PNG o WebP"));

		assertThat(eventos.count()).isZero();
	}

	@Test
	void gifNoSeAcepta() throws Exception {
		BufferedImage img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(img, "gif", out);

		proponer(datos("Gif"), new MockMultipartFile("imagen", "a.gif", "image/gif", out.toByteArray()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.imagen").exists());
	}

	@Test
	void noSePuedeLeerFueraDelDirectorioDeMedia() throws Exception {
		// Lo rechaza el firewall de Spring Security o el handler de recursos: nunca 200
		mvc.perform(get("/media/../application.yaml")).andExpect(status().is4xxClientError());
		mvc.perform(get("/media/eventos/../../application.yaml")).andExpect(status().is4xxClientError());
		mvc.perform(get("/media/eventos/no-existe.png")).andExpect(status().isNotFound());
	}

	// ---------- validaciones ----------

	@Test
	void validaLosCamposObligatorios() throws Exception {
		proponer("{}", null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.titulo").value("El título es obligatorio"))
				.andExpect(jsonPath("$.errores.fechaInicio").value("La fecha de inicio es obligatoria"))
				.andExpect(jsonPath("$.errores.categoria").value("La categoría es obligatoria"))
				.andExpect(jsonPath("$.errores.contactoEmail").value("El email de contacto es obligatorio"));
	}

	@Test
	void validaFormatosYReglas() throws Exception {
		String json = """
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "musica", "contactoEmail": "no-es-email",
				  "linkEntradas": "javascript:alert(1)", "precio": -5,
				  "lugar": { "nombre": "Sin place id", "latitud": 200 } }
				""".formatted(dia(3, 21));

		proponer(json, null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.contactoEmail").value("El email de contacto no es válido"))
				.andExpect(jsonPath("$.errores.linkEntradas").exists())
				.andExpect(jsonPath("$.errores.precio").value("El precio no puede ser negativo"))
				.andExpect(jsonPath("$.errores['lugar.googlePlaceId']").exists())
				.andExpect(jsonPath("$.errores['lugar.latitud']").value("La latitud no es válida"));
	}

	@Test
	void categoriaInexistenteDa400() throws Exception {
		String json = """
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "no-existe", "contactoEmail": "a@example.com" }
				""".formatted(dia(3, 21));

		proponer(json, null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.categoria").value("La categoría 'no-existe' no existe"));
	}

	@Test
	void eventoPasadoOFinAnteriorAlInicioDa400() throws Exception {
		proponer("""
				{ "titulo": "Viejo", "fechaInicio": "%s", "categoria": "musica", "contactoEmail": "a@example.com" }
				""".formatted(dia(-2, 21)), null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.fechaInicio").value("El evento ya pasó: revisá la fecha"));

		proponer("""
				{ "titulo": "Al revés", "fechaInicio": "%s", "fechaFin": "%s", "categoria": "musica",
				  "contactoEmail": "a@example.com" }
				""".formatted(dia(3, 21), dia(2, 21)), null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.fechaFin").value("La fecha de fin no puede ser anterior a la de inicio"));
	}

	@Test
	void instagramInvalidoDa400() throws Exception {
		String json = """
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "musica", "contactoEmail": "a@example.com",
				  "organizador": { "nombre": "Org", "instagram": "no vale con espacios" } }
				""".formatted(dia(3, 21));

		proponer(json, null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores['organizador.instagram']").value("El usuario de Instagram no es válido"));
	}

	@Test
	void faltaLaParteDatosOJsonRoto() throws Exception {
		mvc.perform(multipart(URL).file(new MockMultipartFile("imagen", "a.png", "image/png", png())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Falta la parte 'datos' de la solicitud"));

		proponer("{ esto no es json", null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Los datos enviados no tienen un formato válido"));
	}

	// ---------- límite por IP ----------

	@Test
	void limiteDe5PropuestasPorHoraPorIp() throws Exception {
		for (int i = 1; i <= 5; i++) {
			proponerDesde("10.0.0.1", datos("Evento " + i)).andExpect(status().isCreated());
		}

		proponerDesde("10.0.0.1", datos("Evento 6"))
				.andExpect(status().isTooManyRequests())
				.andExpect(header().exists("Retry-After"))
				.andExpect(jsonPath("$.title").value("Demasiadas solicitudes"))
				.andExpect(jsonPath("$.detail", startsWith("Llegaste al límite de 5 propuestas por hora.")));

		// Otra IP no se ve afectada
		proponerDesde("10.0.0.2", datos("Evento de otra persona")).andExpect(status().isCreated());
		assertThat(eventos.count()).isEqualTo(6);
	}

	@Test
	void lasPropuestasRechazadasPorValidacionNoConsumenElLimite() throws Exception {
		String invalida = """
				{ "titulo": "X", "fechaInicio": "%s", "categoria": "no-existe", "contactoEmail": "a@example.com" }
				""".formatted(dia(3, 21));
		for (int i = 0; i < 6; i++) {
			proponerDesde("10.0.0.3", invalida).andExpect(status().isBadRequest());
		}

		proponerDesde("10.0.0.3", datos("Ahora sí")).andExpect(status().isCreated());
	}

	@Test
	void swaggerDocumentaElMultipart() throws Exception {
		String base = "$.paths['/api/v1/eventos/propuestas'].post.requestBody.content['multipart/form-data']";
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath(base + ".schema.properties.datos").exists())
				.andExpect(jsonPath(base + ".schema.properties.imagen.format").value("binary"))
				.andExpect(jsonPath(base + ".encoding.datos.contentType").value("application/json"))
				.andExpect(jsonPath("$.components.schemas.PropuestaEvento.properties", not(hasKey("estado"))));
	}

	// ---------- helpers ----------

	private ResultActions proponer(String json, MockMultipartFile imagen) throws Exception {
		return mvc.perform(request(json, imagen));
	}

	private ResultActions proponerDesde(String ip, String json) throws Exception {
		return mvc.perform(request(json, null).with(req -> {
			req.setRemoteAddr(ip);
			return req;
		}));
	}

	private static MockMultipartHttpServletRequestBuilder request(String json, MockMultipartFile imagen) {
		var builder = multipart(URL)
				.file(new MockMultipartFile("datos", "", MediaType.APPLICATION_JSON_VALUE,
						json.getBytes(StandardCharsets.UTF_8)));
		if (imagen != null) {
			builder.file(imagen);
		}
		return builder;
	}

	private static String datos(String titulo) {
		return """
				{ "titulo": "%s", "descripcion": "Descripción", "fechaInicio": "%s", "categoria": "musica",
				  "contactoEmail": "vecina@example.com" }
				""".formatted(titulo, dia(3, 21));
	}

	private static String datosConLugar(String titulo, String placeId, String nombreLugar) {
		return """
				{ "titulo": "%s", "fechaInicio": "%s", "categoria": "teatro", "contactoEmail": "a@example.com",
				  "lugar": { "googlePlaceId": "%s", "nombre": "%s", "direccion": "Calle 1, Ayacucho",
				             "latitud": -37.15, "longitud": -58.48, "googleMapsUrl": "https://maps.google.com/?cid=1" } }
				""".formatted(titulo, dia(3, 21), placeId, nombreLugar);
	}

	private static String datosConOrganizador(String titulo, String nombre, String instagram, String email) {
		return """
				{ "titulo": "%s", "fechaInicio": "%s", "categoria": "musica", "contactoEmail": "%s",
				  "organizador": { "nombre": "%s", "instagram": %s } }
				""".formatted(titulo, dia(3, 21), email, nombre, instagram == null ? "null" : "\"" + instagram + "\"");
	}

	private Evento unicoEvento() {
		var todos = eventos.findAll();
		assertThat(todos).hasSize(1);
		return todos.getFirst();
	}

	static byte[] png() throws IOException {
		return imagen("png");
	}

	static byte[] jpg() throws IOException {
		return imagen("jpg");
	}

	/** Cabecera mínima de un WebP (RIFF....WEBPVP8 ). Alcanza para la detección por contenido. */
	static byte[] webp() {
		byte[] b = new byte[64];
		System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, b, 0, 4);
		b[4] = 56;
		System.arraycopy("WEBPVP8 ".getBytes(StandardCharsets.US_ASCII), 0, b, 8, 8);
		return b;
	}

	private static byte[] imagen(String formato) throws IOException {
		BufferedImage img = new BufferedImage(12, 6, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(img, formato, out);
		return out.toByteArray();
	}
}
