package com.quehay.publicidad;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.common.config.OpenApiConfig;
import com.quehay.publicidad.dto.ClicsComercio;
import com.quehay.publicidad.dto.ComercioAdmin;
import com.quehay.publicidad.dto.ComercioAdminRequest;
import com.quehay.publicidad.dto.PagoAdmin;
import com.quehay.publicidad.dto.PagoRequest;
import com.quehay.publicidad.dto.Precios;

import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Tag(name = "Admin · Publicidad", description = "Comercios, cobros, clics y precios (rol ADMIN)")
@SecurityRequirement(name = OpenApiConfig.JWT_ADMIN)
@ApiResponse(responseCode = "401", description = "Sin token o token vencido",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "El usuario no es ADMIN",
		content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
public class ComercioAdminController {

	private final ComercioAdminService service;
	private final PreciosPublicidadService precios;

	@GetMapping("/comercios")
	@Operation(summary = "Lista los comercios (por nombre), opcionalmente de un espacio")
	public List<ComercioAdmin> listar(@RequestParam(required = false) Espacio espacio) {
		return service.listar(espacio);
	}

	@GetMapping("/comercios/{id}")
	@Operation(summary = "Detalle de un comercio")
	public ComercioAdmin obtener(@PathVariable Long id) {
		return service.obtener(id);
	}

	@PostMapping("/comercios")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Crea un comercio",
			description = "abonoMensual null = precio de lista del espacio; vigenteDesde null = hoy. Si es bonificado "
					+ "y no manda vigenteHasta, se muestra un mes sin cobrar; si no, queda sin vigencia hasta el primer pago.")
	public ComercioAdmin crear(@RequestBody @Valid ComercioAdminRequest datos) {
		return service.crear(datos);
	}

	@PutMapping("/comercios/{id}")
	@Operation(summary = "Edita un comercio (reemplaza todos los datos)")
	public ComercioAdmin actualizar(@PathVariable Long id, @RequestBody @Valid ComercioAdminRequest datos) {
		return service.actualizar(id, datos);
	}

	@DeleteMapping("/comercios/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Borra un comercio con sus pagos y clics",
			description = "Para dejar de mostrarlo sin perder la historia, editarlo con activo = false.")
	public void borrar(@PathVariable Long id) {
		service.borrar(id);
	}

	@GetMapping("/comercios/{id}/pagos")
	@Operation(summary = "Pagos del comercio (los últimos primero)")
	public List<PagoAdmin> pagos(@PathVariable Long id) {
		return service.pagos(id);
	}

	@PostMapping("/comercios/{id}/pagos")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Registra un cobro (botón \"Cobrado\") y extiende la vigencia un mes",
			description = "Si sigue vigente, vigenteHasta + 1 mes; si venció o nunca se cobró, un mes desde hoy. "
					+ "El cuerpo es opcional: monto = abono mensual, fecha = hoy.")
	public PagoAdmin registrarPago(@PathVariable Long id, @RequestBody(required = false) @Valid PagoRequest datos) {
		return service.registrarPago(id, datos);
	}

	@GetMapping("/comercios/{id}/clics")
	@Operation(summary = "Clics por día y total",
			description = "desde/hasta en yyyy-MM-dd, ambos inclusive (por defecto los últimos 30 días hasta hoy; "
					+ "máximo 366 días). Incluye los días sin clics con 0.")
	public ClicsComercio clics(@PathVariable Long id,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return service.clics(id, desde, hasta);
	}

	@GetMapping("/cobros/proximos")
	@Operation(summary = "Comercios activos que vencen en los próximos días (incluye los ya vencidos)",
			description = "Para el botón \"Avisar\". Ordenados por vigenteHasta (los más urgentes primero).")
	public List<ComercioAdmin> proximosCobros(
			@RequestParam(defaultValue = "7")
			@Min(value = 0, message = "dias debe ser mayor o igual a 0")
			@Max(value = 365, message = "dias no puede ser mayor a 365") int dias) {
		return service.proximosCobros(dias);
	}

	@GetMapping("/publicidad/precios")
	@Operation(summary = "Precios de la publicidad")
	public Precios precios() {
		return precios.obtener();
	}

	@PutMapping("/publicidad/precios")
	@Operation(summary = "Actualiza los precios y el cupo de destacados por día",
			description = "No cambia el abono de los comercios ya cargados.")
	public Precios actualizarPrecios(@RequestBody @Valid Precios datos) {
		return precios.actualizar(datos);
	}
}
