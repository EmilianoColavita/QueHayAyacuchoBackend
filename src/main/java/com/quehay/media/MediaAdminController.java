package com.quehay.media;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.quehay.common.config.OpenApiConfig;
import com.quehay.media.ValidadorImagen.ImagenValidada;
import com.quehay.media.dto.MediaSubida;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/media")
@RequiredArgsConstructor
@Tag(name = "Admin · Media", description = "Subida de imágenes (rol ADMIN)")
@SecurityRequirement(name = OpenApiConfig.JWT_ADMIN)
public class MediaAdminController {

	static final String CARPETA = "admin";

	private final ValidadorImagen validador;
	private final StorageService storage;

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Sube una imagen y devuelve su URL pública",
			description = "Multipart con la parte `imagen`: JPG, PNG o WebP (detectado por el contenido), hasta 5 MB. "
					+ "Medida recomendada 1200×630. La URL devuelta se usa como `imagenUrl` de eventos y lugares.")
	@ApiResponse(responseCode = "400", description = "La imagen no es JPG, PNG ni WebP",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "401", description = "Sin token o token vencido",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "403", description = "El usuario no es ADMIN",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "413", description = "La imagen supera los 5 MB",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	public MediaSubida subir(
			@Parameter(description = "JPG, PNG o WebP, hasta 5 MB") @RequestPart("imagen") MultipartFile imagen) {
		ImagenValidada validada = validador.validar(imagen);
		return new MediaSubida(storage.guardar(CARPETA, validada.contenido(), validada.tipo()).url());
	}
}
