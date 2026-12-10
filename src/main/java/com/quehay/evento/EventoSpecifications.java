package com.quehay.evento;

import java.text.Normalizer;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.quehay.common.EstadoPublicacion;
import com.quehay.evento.dto.FiltroEventos;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/** Consulta del listado público de eventos. */
final class EventoSpecifications {

	private static final String CON_TILDES = "áàäâéèëêíìïîóòöôúùüûñÁÀÄÂÉÈËÊÍÌÏÎÓÒÖÔÚÙÜÛÑ";
	private static final String SIN_TILDES = "aaaaeeeeiiiioooouuuunAAAAEEEEIIIIOOOOUUUUN";

	private EventoSpecifications() {
	}

	/**
	 * Solo PUBLICADO y que no hayan terminado.
	 * <p>
	 * Rango de días [inicioRango, finRango): un evento de hasta 24 h pertenece solo al día en que
	 * empieza (una peña de 21:00 a 01:00 es "del jueves"). Uno de más de 24 h ({@code multiDia})
	 * aparece en todos los días que abarca.
	 *
	 * @param inicioRango 00:00 del día "desde", o null
	 * @param finRango    00:00 del día siguiente a "hasta" (exclusivo), o null
	 */
	static Specification<Evento> publicos(FiltroEventos filtro, OffsetDateTime inicioRango,
			OffsetDateTime finRango, OffsetDateTime ahora) {
		return (root, query, cb) -> {
			List<Predicate> condiciones = new ArrayList<>();
			condiciones.add(cb.equal(root.get("estado"), EstadoPublicacion.PUBLICADO));

			Expression<OffsetDateTime> inicio = root.get("fechaInicio");
			Expression<OffsetDateTime> termina = cb.coalesce(root.get("fechaFin"), inicio);
			condiciones.add(cb.greaterThanOrEqualTo(termina, ahora));
			if (inicioRango != null) {
				Predicate multiDia = cb.isTrue(root.get("multiDia"));
				condiciones.add(cb.or(
						cb.and(multiDia, cb.greaterThanOrEqualTo(termina, inicioRango)),
						cb.and(cb.not(multiDia), cb.greaterThanOrEqualTo(inicio, inicioRango))));
			}
			if (finRango != null) {
				condiciones.add(cb.lessThan(inicio, finRango));
			}
			if (filtro.categoria() != null && !filtro.categoria().isBlank()) {
				condiciones.add(cb.equal(root.get("categoria").get("slug"), filtro.categoria().trim()));
			}
			if (filtro.gratis() != null) {
				condiciones.add(cb.equal(root.get("gratis"), filtro.gratis()));
			}
			if (filtro.destacado() != null) {
				Predicate vigente = destacadoVigente(root, cb, ahora);
				condiciones.add(filtro.destacado() ? vigente : cb.not(vigente));
			}
			if (filtro.q() != null && !filtro.q().isBlank()) {
				String patron = "%" + escaparLike(normalizar(filtro.q().trim())) + "%";
				condiciones.add(cb.or(
						cb.like(normalizado(cb, root.get("titulo")), patron, '\\'),
						cb.like(normalizado(cb, root.get("descripcion")), patron, '\\')));
			}
			return cb.and(condiciones.toArray(Predicate[]::new));
		};
	}

	private static Predicate destacadoVigente(Root<Evento> root, CriteriaBuilder cb, OffsetDateTime ahora) {
		return cb.and(
				cb.isTrue(root.get("destacado")),
				cb.or(cb.isNull(root.get("destacadoHasta")),
						cb.greaterThan(root.get("destacadoHasta"), ahora)));
	}

	/**
	 * Sin tildes y en minúsculas, del lado de la base (translate de Postgres, sin extensiones).
	 * Primero se quitan las tildes, así lower() solo trabaja con ASCII y no depende del locale.
	 */
	private static Expression<String> normalizado(CriteriaBuilder cb, Expression<String> campo) {
		return cb.lower(cb.function("translate", String.class, cb.coalesce(campo, ""),
				cb.literal(CON_TILDES), cb.literal(SIN_TILDES)));
	}

	static String normalizar(String texto) {
		return Normalizer.normalize(texto, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT);
	}

	private static String escaparLike(String texto) {
		return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
