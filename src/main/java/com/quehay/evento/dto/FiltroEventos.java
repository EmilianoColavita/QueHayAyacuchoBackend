package com.quehay.evento.dto;

import java.time.LocalDate;

/**
 * Filtros del listado público. Todos opcionales.
 *
 * @param desde     día (hora de Ayacucho) desde el que buscar, inclusive
 * @param hasta     día hasta el que buscar, inclusive
 * @param categoria slug de la categoría
 * @param gratis    true: solo gratis; false: solo pagos
 * @param destacado true: solo destacados vigentes; false: solo no destacados
 * @param q         texto a buscar en título y descripción (sin distinguir tildes ni mayúsculas)
 */
public record FiltroEventos(LocalDate desde, LocalDate hasta, String categoria, Boolean gratis, Boolean destacado,
		String q) {
}
