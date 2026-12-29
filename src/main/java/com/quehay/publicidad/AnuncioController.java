package com.quehay.publicidad;

import java.util.List;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.publicidad.dto.Anuncio;
import com.quehay.publicidad.dto.ClicRegistrado;
import com.quehay.publicidad.dto.Precios;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Publicidad", description = "Anuncios de comercios locales y precios")
public class AnuncioController {

	private final AnuncioService anuncios;
	private final PreciosPublicidadService precios;

	@GetMapping("/anuncios")
	@Operation(summary = "Anuncios vigentes de un espacio",
			description = "Solo comercios activos con abono vigente hoy. Con categoria: primero los que apuntan a esa "
					+ "categoría y después los generales. DESTACADO_ARRIBA devuelve como mucho uno. "
					+ "Nunca incluye el destino ni montos.")
	public List<Anuncio> listar(
			@RequestParam Espacio espacio,
			@Parameter(description = "Slug de la categoría que se está mirando (opcional)")
			@RequestParam(required = false) String categoria) {
		return anuncios.listar(espacio, categoria);
	}

	@PostMapping("/anuncios/{id}/clic")
	@Operation(summary = "Registra un clic y devuelve el destino",
			description = "Suma un clic al contador del día del comercio. El front redirige (302) a destinoUrl.")
	@ApiResponse(responseCode = "200", description = "Clic contado")
	@ApiResponse(responseCode = "404", description = "El anuncio no existe o no está vigente",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	public ClicRegistrado clic(@PathVariable Long id) {
		return anuncios.registrarClic(id);
	}

	@GetMapping("/publicidad/precios")
	@Operation(summary = "Precios de la publicidad (pesos enteros)")
	public Precios precios() {
		return precios.obtener();
	}
}
