package com.quehay.noticia;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.common.PaginaResponse;
import com.quehay.noticia.dto.NoticiaDetalle;
import com.quehay.noticia.dto.NoticiaResumen;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/noticias")
@RequiredArgsConstructor
@Tag(name = "Noticias")
public class NoticiaController {

	private final NoticiaService service;

	@GetMapping
	@Operation(summary = "Lista noticias publicadas, de la más nueva a la más vieja")
	public PaginaResponse<NoticiaResumen> listar(
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "page debe ser mayor o igual a 0") int page,
			@RequestParam(defaultValue = "10")
			@Min(value = 1, message = "size debe ser al menos 1")
			@Max(value = 100, message = "size no puede ser mayor a 100") int size) {
		return service.listarPublicas(page, size);
	}

	@GetMapping("/{slug}")
	@Operation(summary = "Detalle de una noticia publicada")
	public NoticiaDetalle obtener(@PathVariable String slug) {
		return service.obtenerPublica(slug);
	}
}
