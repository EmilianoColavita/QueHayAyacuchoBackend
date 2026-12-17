package com.quehay.lugar;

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

import com.quehay.common.config.OpenApiConfig;
import com.quehay.lugar.dto.LugarAdmin;
import com.quehay.lugar.dto.LugarAdminRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/lugares")
@RequiredArgsConstructor
@Tag(name = "Admin · Lugares", description = "Gestión de lugares (rol ADMIN)")
@SecurityRequirement(name = OpenApiConfig.JWT_ADMIN)
@ApiResponse(responseCode = "401", description = "Sin token o token vencido",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "El usuario no es ADMIN",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
public class LugarAdminController {

	private final LugarAdminService service;

	@GetMapping
	@Operation(summary = "Lista todos los lugares, por nombre (tengan o no eventos publicados)")
	public List<LugarAdmin> listar() {
		return service.listar();
	}

	@GetMapping("/{id}")
	@Operation(summary = "Detalle de un lugar")
	public LugarAdmin obtener(@PathVariable Long id) {
		return service.obtener(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Crea un lugar", description = "409 si el `googlePlaceId` ya está cargado en otro lugar.")
	public LugarAdmin crear(@RequestBody @Valid LugarAdminRequest datos) {
		return service.crear(datos);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Edita un lugar", description = "Reemplaza los datos editables; el slug no cambia.")
	public LugarAdmin actualizar(@PathVariable Long id, @RequestBody @Valid LugarAdminRequest datos) {
		return service.actualizar(id, datos);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Borra un lugar", description = "409 si tiene eventos (en cualquier estado).")
	public void borrar(@PathVariable Long id) {
		service.borrar(id);
	}
}
