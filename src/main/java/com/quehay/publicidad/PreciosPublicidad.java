package com.quehay.publicidad;

import java.time.OffsetDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Precios vigentes de la publicidad (montos en pesos enteros). Tabla de una sola fila (id = 1, creada en V7). */
@Entity
@Table(name = "precios_publicidad")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PreciosPublicidad {

	public static final short ID = 1;

	@Id
	private Short id;

	@Column(name = "destacado_arriba", nullable = false)
	private int destacadoArriba;

	@Column(name = "entre_eventos", nullable = false)
	private int entreEventos;

	@Column(nullable = false)
	private int vidriera;

	@Column(name = "evento_destacado", nullable = false)
	private int eventoDestacado;

	@Column(name = "primer_mes_bonificado", nullable = false)
	private boolean primerMesBonificado;

	@Column(name = "cupo_destacados_por_dia", nullable = false)
	private int cupoDestacadosPorDia;

	@UpdateTimestamp
	@Column(name = "actualizado_en", nullable = false)
	private OffsetDateTime actualizadoEn;

	/** Abono mensual de lista del espacio. */
	public int precioDe(Espacio espacio) {
		return switch (espacio) {
			case DESTACADO_ARRIBA -> destacadoArriba;
			case ENTRE_EVENTOS -> entreEventos;
			case VIDRIERA -> vidriera;
		};
	}
}
