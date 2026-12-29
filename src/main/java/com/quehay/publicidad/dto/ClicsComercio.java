package com.quehay.publicidad.dto;

import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** Clics de un comercio en un rango de días: uno por día (con 0 los días sin clics) y el total. */
@Schema(description = "Clics por día de un comercio")
public record ClicsComercio(LocalDate desde, LocalDate hasta, long total, List<ClicDia> dias) {
}
