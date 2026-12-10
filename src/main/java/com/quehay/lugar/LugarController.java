package com.quehay.lugar;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.lugar.dto.LugarDetalle;
import com.quehay.lugar.dto.LugarResumen;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/lugares")
@RequiredArgsConstructor
@Tag(name = "Lugares")
public class LugarController {

	private final LugarService service;

	@GetMapping
	@Operation(summary = "Lista los lugares con eventos publicados, por nombre")
	public List<LugarResumen> listar() {
		return service.listarPublicos();
	}

	@GetMapping("/{slug}")
	@Operation(summary = "Detalle de un lugar con sus próximos eventos (máx. 20)")
	public LugarDetalle obtener(@PathVariable String slug) {
		return service.obtenerPublico(slug);
	}
}
