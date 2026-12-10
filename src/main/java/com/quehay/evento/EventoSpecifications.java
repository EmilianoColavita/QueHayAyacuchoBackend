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
	 * Solo PUBLICADO y que no hayan terminado. Un evento entra en el rango [desde, hasta)
	 * si se superpone con él (sirve para eventos de varios días).
	 *
	 * @param desde inicio del rango (nunca antes de "ahora")
	 * @param hasta fin exclusivo del rango, o null
	 */
	static Specification<Evento> publicos(FiltroEventos filtro, OffsetDateTime desde, OffsetDateTime hasta,
			OffsetDateTime ahora) {
		return (root, query, cb) -> {
			List<Predicate> condiciones = new ArrayList<>();
			condiciones.add(cb.equal(root.get("estado"), EstadoPublicacion.PUBLICADO));

			Expression<OffsetDateTime> termina = cb.coalesce(root.get("fechaFin"), root.get("fechaInicio"));
			condiciones.add(cb.greaterThanOrEqualTo(termina, desde));
			if (hasta != null) {
				condiciones.add(cb.lessThan(root.get("fechaInicio"), hasta));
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
