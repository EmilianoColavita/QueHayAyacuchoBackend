package com.quehay.propuesta;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.quehay.propuesta.dto.PropuestaEvento;
import com.quehay.propuesta.dto.PropuestaRecibida;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/eventos/propuestas")
@RequiredArgsConstructor
@Tag(name = "Propuestas", description = "Formulario público \"Publicá tu evento\"")
public class PropuestaController {

	private final PropuestaService service;
	private final LimitePropuestasPorIp limite;

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Propone un evento (queda pendiente de moderación)",
			description = """
					Multipart con dos partes:
					- `datos` (**application/json**, obligatoria): ver el schema `PropuestaEvento`.
					- `imagen` (archivo, opcional): JPG, PNG o WebP de hasta 5 MB. Medida recomendada 1200×630; \
					el back no recorta. El tipo se valida por el contenido, no por la extensión.

					El evento se crea con estado PENDIENTE y origen FORMULARIO: no aparece en ningún endpoint \
					público hasta que un admin lo apruebe. Si llega `lugar.googlePlaceId` de un lugar que ya existe, \
					se reutiliza ese lugar. \
					El organizador se reutiliza si coincide el Instagram, o el email de contacto y el nombre; \
					sus datos no se modifican.

					Límite: 5 propuestas aceptadas por hora por IP (configurable). Si el envío pasa por el \
					servidor de Next, este tiene que reenviar la IP real del cliente en `X-Forwarded-For`.""",
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
					mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
					encoding = @Encoding(name = "datos", contentType = MediaType.APPLICATION_JSON_VALUE))))
	@ApiResponse(responseCode = "201", description = "Propuesta recibida")
	@ApiResponse(responseCode = "400", description = "Datos o imagen inválidos (errores: { campo: mensaje })",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "413", description = "La imagen supera los 5 MB",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "429", description = "Límite de propuestas por IP superado (header Retry-After)",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	public PropuestaRecibida proponer(
			@RequestPart("datos") @Valid PropuestaEvento datos,
			@Parameter(description = "Imagen del evento: JPG, PNG o WebP, hasta 5 MB")
			@RequestPart(value = "imagen", required = false) MultipartFile imagen,
			HttpServletRequest request) {
		// La IP ya viene resuelta por Tomcat (RemoteIpValve) desde X-Forwarded-For, solo si el
		// salto anterior es un proxy de confianza. Ver server.tomcat.remoteip en application.yaml.
		String ip = request.getRemoteAddr();
		Instant registrado = limite.consumir(ip);
		try {
			return service.crear(datos, imagen);
		} catch (RuntimeException e) {
			// Solo cuentan las propuestas aceptadas
			limite.devolver(ip, registrado);
			throw e;
		}
	}
}
