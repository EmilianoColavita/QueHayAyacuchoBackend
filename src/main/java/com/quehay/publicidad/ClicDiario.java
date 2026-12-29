package com.quehay.publicidad;

import java.io.Serializable;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Clics de un comercio en un día (hora de Ayacucho). Se escribe solo con el upsert atómico de
 * {@link ClicDiarioRepository#sumarClic}; la entidad es de lectura.
 */
@Entity
@Table(name = "clic_diario")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClicDiario {

	@EmbeddedId
	private Id id;

	@Column(nullable = false)
	private int clics;

	@Embeddable
	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor(access = AccessLevel.PROTECTED)
	public static class Id implements Serializable {

		@Column(name = "comercio_id", nullable = false)
		private Long comercioId;

		@Column(nullable = false)
		private LocalDate fecha;
	}
}
