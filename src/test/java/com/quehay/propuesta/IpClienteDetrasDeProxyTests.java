package com.quehay.propuesta;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import com.quehay.TestcontainersConfiguration;
import com.quehay.common.Fechas;
import com.quehay.evento.EventoRepository;

/**
 * Con Tomcat real (no MockMvc): verifica cómo se resuelve la IP del cliente desde X-Forwarded-For
 * (RemoteIpValve, server.forward-headers-strategy=native). El test se conecta desde 127.0.0.1, que es
 * un proxy de confianza, igual que el servidor de Next en la red interna.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "app.propuestas.limite-por-ip=1")
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class IpClienteDetrasDeProxyTests {

	@Value("${local.server.port}")
	private int puerto;

	@Autowired
	private EventoRepository eventos;

	@Autowired
	private LimitePropuestasPorIp limite;

	private RestClient cliente;

	@BeforeEach
	void setUp() {
		limite.reiniciar();
		cliente = RestClient.create("http://localhost:" + puerto);
	}

	@AfterEach
	void limpiar() {
		eventos.deleteAll();
	}

	@Test
	void usaLaIpRealDeXForwardedForYNoSePuedeFalsear() {
		assertThat(proponer("203.0.113.7")).isEqualTo(201);
		// Mismo cliente: el proxy de confianza agrega su IP real a la derecha. Lo que el cliente
		// inventa a la izquierda no sirve para esquivar el límite.
		assertThat(proponer("198.51.100.99, 203.0.113.7")).isEqualTo(429);
		// Otro cliente
		assertThat(proponer("203.0.113.8")).isEqualTo(201);
	}

	private int proponer(String xForwardedFor) {
		String json = """
				{ "titulo": "Evento %s", "fechaInicio": "%s", "categoria": "musica", "contactoEmail": "a@example.com" }
				""".formatted(xForwardedFor, OffsetDateTime.now(Fechas.ZONA).plusDays(2));
		HttpHeaders parteJson = new HttpHeaders();
		parteJson.setContentType(MediaType.APPLICATION_JSON);
		var cuerpo = new LinkedMultiValueMap<String, Object>();
		cuerpo.add("datos", new HttpEntity<>(json.getBytes(StandardCharsets.UTF_8), parteJson));

		return cliente.post()
				.uri("/api/v1/eventos/propuestas")
				.header("X-Forwarded-For", xForwardedFor)
				.contentType(MediaType.MULTIPART_FORM_DATA)
				.body(cuerpo)
				.exchange((req, res) -> res.getStatusCode().value());
	}
}
