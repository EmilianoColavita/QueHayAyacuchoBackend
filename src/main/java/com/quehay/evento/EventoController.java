package com.quehay.evento;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.common.PaginaResponse;
import com.quehay.evento.dto.EventoDetalle;
import com.quehay.evento.dto.EventoResumen;
import com.quehay.evento.dto.FiltroEventos;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/eventos")
@RequiredArgsConstructor
@Tag(name = "Eventos")
public class EventoController {

	private final EventoService service;

	@GetMapping
	@Operation(summary = "Lista eventos publicados",
			description = "Solo eventos que todavía no terminaron, ordenados por fecha de inicio. "
					+ "Un evento de varios días aparece en cualquier día del rango en que esté ocurriendo.")
	public PaginaResponse<EventoResumen> listar(
			@Parameter(description = "Día desde (yyyy-MM-dd, hora de Ayacucho), inclusive")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@Parameter(description = "Día hasta (yyyy-MM-dd, hora de Ayacucho), inclusive")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@Parameter(description = "Slug de la categoría, p. ej. 'musica'")
			@RequestParam(required = false) String categoria,
			@Parameter(description = "true: solo gratis · false: solo pagos")
			@RequestParam(required = false) Boolean gratis,
			@Parameter(description = "true: solo destacados vigentes · false: solo no destacados")
			@RequestParam(required = false) Boolean destacado,
			@Parameter(description = "Búsqueda en título y descripción (ignora tildes y mayúsculas)")
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "page debe ser mayor o igual a 0") int page,
			@RequestParam(defaultValue = "20")
			@Min(value = 1, message = "size debe ser al menos 1")
			@Max(value = 100, message = "size no puede ser mayor a 100") int size) {
		return service.listarPublicos(new FiltroEventos(desde, hasta, categoria, gratis, destacado, q), page, size);
	}

	@GetMapping("/{slug}")
	@Operation(summary = "Detalle de un evento publicado")
	public EventoDetalle obtener(@PathVariable String slug) {
		return service.obtenerPublico(slug);
	}
}
