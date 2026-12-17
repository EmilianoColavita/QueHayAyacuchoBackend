package com.quehay.evento.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.quehay.categoria.dto.CategoriaRef;
import com.quehay.common.EstadoPublicacion;
import com.quehay.evento.OrigenEvento;
import com.quehay.lugar.dto.LugarRefAdmin;
import com.quehay.organizador.dto.OrganizadorAdmin;

import io.swagger.v3.oas.annotations.media.Schema;

/** Evento completo para el panel de admin: incluye estado, origen y datos de contacto (no públicos). */
public record EventoAdmin(
		Long id,
		String slug,
		String titulo,
		String descripcion,
		OffsetDateTime fechaInicio,
		OffsetDateTime fechaFin,
		boolean horaAConfirmar,
		BigDecimal precio,
		boolean gratis,
		String linkEntradas,
		String imagenUrl,
		EstadoPublicacion estado,
		@Schema(description = "Marca de destacado tal como está guardada (puede estar vencida)") boolean destacado,
		@Schema(description = "Vencimiento del destacado; null = sin vencimiento") OffsetDateTime destacadoHasta,
		@Schema(description = "destacado && (destacadoHasta null o futuro): lo que ve el sitio público") boolean destacadoVigente,
		OrigenEvento origen,
		String origenRef,
		@Schema(description = "Email de quien lo propuso. Nunca se expone en la API pública") String contactoEmail,
		CategoriaRef categoria,
		LugarRefAdmin lugar,
		OrganizadorAdmin organizador,
		OffsetDateTime creadoEn,
		OffsetDateTime actualizadoEn) {
}
