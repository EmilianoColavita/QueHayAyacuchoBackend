package com.quehay.publicidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Respuesta del clic: adónde redirigir (el front hace el 302 desde /a/[id]). */
public record ClicRegistrado(@Schema(example = "https://wa.me/5492296123456") String destinoUrl) {
}
