package com.quehay.publicidad;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.publicidad.dto.Anuncio;
import com.quehay.publicidad.dto.ClicRegistrado;

import lombok.RequiredArgsConstructor;

/** Anuncios públicos y conteo de clics. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnuncioService {

	private final ComercioRepository comercios;
	private final ClicDiarioRepository clics;
	private final Clock clock;

	/**
	 * Anuncios vigentes hoy en el espacio. Sin categoría: todos (primero los que llevan más tiempo).
	 * Con categoría: primero los que apuntan a esa categoría y después los generales; los que apuntan
	 * solo a otras categorías no se muestran. DESTACADO_ARRIBA devuelve como mucho uno (un comercio por vez).
	 */
	public List<Anuncio> listar(Espacio espacio, String categoria) {
		List<Comercio> vigentes = comercios.findVigentes(espacio, LocalDate.now(clock));
		Stream<Comercio> elegidos;
		String slug = categoria == null || categoria.isBlank() ? null : categoria.strip();
		if (slug == null) {
			elegidos = vigentes.stream();
		} else {
			List<Comercio> ordenados = new ArrayList<>();
			vigentes.stream().filter(c -> c.apuntaA(slug)).forEach(ordenados::add);
			vigentes.stream().filter(Comercio::isGeneral).forEach(ordenados::add);
			elegidos = ordenados.stream();
		}
		if (espacio == Espacio.DESTACADO_ARRIBA) {
			elegidos = elegidos.limit(1);
		}
		return elegidos.map(Anuncio::de).toList();
	}

	/** Suma un clic al contador de hoy y devuelve el destino. 404 si el anuncio no está vigente. */
	@Transactional
	public ClicRegistrado registrarClic(Long id) {
		LocalDate hoy = LocalDate.now(clock);
		Comercio comercio = comercios.findVigente(id, hoy)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe el anuncio " + id));
		clics.sumarClic(comercio.getId(), hoy);
		return new ClicRegistrado(comercio.getDestinoUrl());
	}
}
