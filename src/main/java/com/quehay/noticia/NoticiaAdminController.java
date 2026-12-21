package com.quehay.noticia;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.PaginaResponse;
import com.quehay.common.config.OpenApiConfig;
import com.quehay.noticia.dto.CambioEstadoNoticia;
import com.quehay.noticia.dto.NoticiaAdmin;
import com.quehay.noticia.dto.NoticiaAdminRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/noticias")
@RequiredArgsConstructor
@Tag(name = "Admin · Noticias", description = "Gestión de noticias (rol ADMIN)")
@SecurityRequirement(name = OpenApiConfig.JWT_ADMIN)
@ApiResponse(responseCode = "401", description = "Sin token o token vencido",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "El usuario no es ADMIN",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
public class NoticiaAdminController {

	private final NoticiaAdminService service;

	@GetMapping
	@Operation(summary = "Lista noticias en cualquier estado (incluidas las programadas), las últimas cargadas primero")
	public PaginaResponse<NoticiaAdmin> listar(
			@Parameter(description = "PENDIENTE, PUBLICADO o RECHAZADO; sin valor = todas")
			@RequestParam(required = false) EstadoPublicacion estado,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "page debe ser mayor o igual a 0") int page,
			@RequestParam(defaultValue = "20")
			@Min(value = 1, message = "size debe ser al menos 1")
			@Max(value = 100, message = "size no puede ser mayor a 100") int size) {
		return service.listar(estado, page, size);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Detalle de una noticia (cualquier estado)")
	public NoticiaAdmin obtener(@PathVariable Long id) {
		return service.obtener(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Crea una noticia",
			description = "Nace PUBLICADO salvo que se mande `estado`. Publicada sin `publicadaEn` = ahora; con fecha "
					+ "futura queda programada. `imagenUrl` tiene que ser una URL devuelta por POST /admin/media.")
	public NoticiaAdmin crear(@RequestBody @Valid NoticiaAdminRequest datos) {
		return service.crear(datos);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Edita una noticia",
			description = "Reemplaza los datos editables. El slug no cambia; `estado` y `publicadaEn` null = no cambian.")
	public NoticiaAdmin actualizar(@PathVariable Long id, @RequestBody @Valid NoticiaAdminRequest datos) {
		return service.actualizar(id, datos);
	}

	@PatchMapping("/{id}/estado")
	@Operation(summary = "Publica u oculta una noticia")
	public NoticiaAdmin cambiarEstado(@PathVariable Long id, @RequestBody @Valid CambioEstadoNoticia cambio) {
		return service.cambiarEstado(id, cambio);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Borra una noticia")
	public void borrar(@PathVariable Long id) {
		service.borrar(id);
	}
}
