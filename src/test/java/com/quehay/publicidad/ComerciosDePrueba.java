package com.quehay.publicidad;

import java.time.LocalDate;

import com.quehay.categoria.CategoriaRepository;
import com.quehay.common.Fechas;

/** Arma comercios para los tests de integración. */
final class ComerciosDePrueba {

	private ComerciosDePrueba() {
	}

	static LocalDate hoy() {
		return LocalDate.now(Fechas.ZONA);
	}

	/** Comercio activo vigente desde hace 5 días (o antes, si ya venció) hasta dentro de `diasHasta` días (negativo = vencido). */
	static Comercio comercio(ComercioRepository repo, CategoriaRepository categorias, String nombre, Espacio espacio,
			int diasHasta, String... categoriaSlugs) {
		Comercio c = new Comercio(nombre, espacio);
		c.setRubro("Rubro de " + nombre);
		c.setTexto("Texto de " + nombre);
		c.setDestinoTipo(DestinoTipo.WEB);
		c.setDestinoUrl("https://example.com/" + nombre.toLowerCase().replace(' ', '-'));
		c.setAbonoMensual(25000);
		c.setVigenteDesde(hoy().minusDays(Math.max(5, 5 - diasHasta)));
		c.setVigenteHasta(hoy().plusDays(diasHasta));
		for (String slug : categoriaSlugs) {
			c.getCategorias().add(categorias.findBySlug(slug).orElseThrow());
		}
		return repo.save(c);
	}
}
