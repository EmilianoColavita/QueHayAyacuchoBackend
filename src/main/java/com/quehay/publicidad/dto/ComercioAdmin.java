package com.quehay.publicidad.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.quehay.categoria.Categoria;
import com.quehay.common.Fechas;
import com.quehay.publicidad.Comercio;
import com.quehay.publicidad.DestinoTipo;
import com.quehay.publicidad.Espacio;

import io.swagger.v3.oas.annotations.media.Schema;

/** Comercio visto desde el panel (todos los campos). */
@Schema(description = "Comercio con abono de publicidad (vista de admin)")
public record ComercioAdmin(
		Long id,
		String nombre,
		String rubro,
		String texto,
		DestinoTipo destinoTipo,
		String destinoUrl,
		Espacio espacio,
		@Schema(description = "Slugs de las categorías a las que apunta (vacío = general)") List<String> categorias,
		String logoUrl,
		String imagenUrl,
		@Schema(description = "Pesos enteros por mes") int abonoMensual,
		LocalDate vigenteDesde,
		@Schema(description = "Último día pago, inclusive (null = todavía sin cobrar)", nullable = true)
		LocalDate vigenteHasta,
		boolean bonificado,
		boolean activo,
		String notas,
		@Schema(description = "Hoy se muestra en la web") boolean vigente,
		@Schema(description = "Días hasta vigenteHasta (0 = vence hoy, negativo = vencido; null sin vigenteHasta)",
				nullable = true)
		Long diasRestantes,
		OffsetDateTime creadoEn,
		OffsetDateTime actualizadoEn) {

	public static ComercioAdmin de(Comercio c, LocalDate hoy) {
		List<String> categorias = c.getCategorias().stream()
				.sorted((a, b) -> a.getId().compareTo(b.getId()))
				.map(Categoria::getSlug)
				.toList();
		Long diasRestantes = c.getVigenteHasta() == null ? null : ChronoUnit.DAYS.between(hoy, c.getVigenteHasta());
		return new ComercioAdmin(c.getId(), c.getNombre(), c.getRubro(), c.getTexto(), c.getDestinoTipo(),
				c.getDestinoUrl(), c.getEspacio(), categorias, c.getLogoUrl(), c.getImagenUrl(), c.getAbonoMensual(),
				c.getVigenteDesde(), c.getVigenteHasta(), c.isBonificado(), c.isActivo(), c.getNotas(),
				c.isVigente(hoy), diasRestantes, Fechas.enZonaLocal(c.getCreadoEn()),
				Fechas.enZonaLocal(c.getActualizadoEn()));
	}
}
