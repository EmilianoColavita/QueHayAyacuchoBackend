package com.quehay.common;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/** Página de resultados. Forma estable para el frontend (no se serializa el Page de Spring). */
public record PaginaResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	public static <E, T> PaginaResponse<T> de(Page<E> pagina, Function<E, T> mapper) {
		return new PaginaResponse<>(
				pagina.getContent().stream().map(mapper).toList(),
				pagina.getNumber(),
				pagina.getSize(),
				pagina.getTotalElements(),
				pagina.getTotalPages());
	}
}
