package com.quehay.evento;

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
import com.quehay.evento.dto.CambioDestacado;
import com.quehay.evento.dto.CambioEstado;
import com.quehay.evento.dto.EventoAdmin;
import com.quehay.evento.dto.EventoAdminRequest;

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
@RequestMapping("/api/v1/admin/eventos")
@RequiredArgsConstructor
@Tag(name = "Admin · Eventos", description = "Gestión de eventos y moderación de propuestas (rol ADMIN)")
@SecurityRequirement(name = OpenApiConfig.JWT_ADMIN)
@ApiResponse(responseCode = "401", description = "Sin token o token vencido",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "El usuario no es ADMIN",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
public class EventoAdminController {

	private final EventoAdminService service;

	@GetMapping
	@Operation(summary = "Lista eventos en cualquier estado (cola de moderación con estado=PENDIENTE)",
			description = "Incluye los pasados. Con `estado=PENDIENTE` ordena del más viejo al más nuevo según "
					+ "cuándo llegó (cola de moderación); si no, por fecha de inicio descendente.")
	public PaginaResponse<EventoAdmin> listar(
			@Parameter(description = "PENDIENTE, PUBLICADO o RECHAZADO; sin valor = todos")
			@RequestParam(required = false) EstadoPublicacion estado,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "page debe ser mayor o igual a 0") int page,
			@RequestParam(defaultValue = "20")
			@Min(value = 1, message = "size debe ser al menos 1")
			@Max(value = 100, message = "size no puede ser mayor a 100") int size) {
		return service.listar(estado, page, size);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Detalle de un evento (cualquier estado, con datos de contacto)")
	public EventoAdmin obtener(@PathVariable Long id) {
		return service.obtener(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Crea un evento (origen ADMIN)",
			description = "Nace PUBLICADO salvo que se mande `estado`. Con `horaAConfirmar` se guarda de 00:00 a 23:59 "
					+ "de ese día. `imagenUrl` tiene que ser una URL devuelta por POST /admin/media.")
	public EventoAdmin crear(@RequestBody @Valid EventoAdminRequest datos) {
		return service.crear(datos);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Edita un evento",
			description = "Reemplaza los datos editables. El slug no cambia (los links compartidos siguen andando); "
					+ "`estado` null lo deja como estaba; el destacado se cambia con PATCH .../destacado.")
	public EventoAdmin actualizar(@PathVariable Long id, @RequestBody @Valid EventoAdminRequest datos) {
		return service.actualizar(id, datos);
	}

	@PatchMapping("/{id}/estado")
	@Operation(summary = "Modera un evento: PUBLICADO aprueba, RECHAZADO rechaza, PENDIENTE lo vuelve a la cola")
	public EventoAdmin cambiarEstado(@PathVariable Long id, @RequestBody @Valid CambioEstado cambio) {
		return service.cambiarEstado(id, cambio);
	}

	@PatchMapping("/{id}/destacado")
	@Operation(summary = "Marca o desmarca un evento como destacado",
			description = "`destacadoHasta` opcional (futuro); null = sin vencimiento. Al marcar, 409 si algún día del "
					+ "evento ya tiene `cupoDestacadosPorDia` eventos destacados (ver /publicidad/precios).")
	public EventoAdmin cambiarDestacado(@PathVariable Long id, @RequestBody @Valid CambioDestacado cambio) {
		return service.cambiarDestacado(id, cambio);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Borra un evento")
	public void borrar(@PathVariable Long id) {
		service.borrar(id);
	}
}
