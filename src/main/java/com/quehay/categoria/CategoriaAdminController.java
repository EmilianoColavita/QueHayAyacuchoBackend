package com.quehay.categoria;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.categoria.dto.CategoriaAdmin;
import com.quehay.categoria.dto.CategoriaAdminRequest;
import com.quehay.common.config.OpenApiConfig;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/categorias")
@RequiredArgsConstructor
@Tag(name = "Admin · Categorías", description = "Gestión de categorías (rol ADMIN)")
@SecurityRequirement(name = OpenApiConfig.JWT_ADMIN)
@ApiResponse(responseCode = "401", description = "Sin token o token vencido",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "El usuario no es ADMIN",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
public class CategoriaAdminController {

	private final CategoriaAdminService service;

	@GetMapping
	@Operation(summary = "Lista las categorías en el orden de GET /categorias, con su cantidad de eventos")
	public List<CategoriaAdmin> listar() {
		return service.listar();
	}

	@GetMapping("/{id}")
	@Operation(summary = "Detalle de una categoría")
	public CategoriaAdmin obtener(@PathVariable Long id) {
		return service.obtener(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Crea una categoría", description = "Se agrega al final. 409 si ya existe una con ese nombre.")
	public CategoriaAdmin crear(@RequestBody @Valid CategoriaAdminRequest datos) {
		return service.crear(datos);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Edita una categoría", description = "Reemplaza nombre e ícono; el slug no cambia.")
	public CategoriaAdmin actualizar(@PathVariable Long id, @RequestBody @Valid CategoriaAdminRequest datos) {
		return service.actualizar(id, datos);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Borra una categoría", description = "409 si tiene eventos (en cualquier estado).")
	public void borrar(@PathVariable Long id) {
		service.borrar(id);
	}
}
