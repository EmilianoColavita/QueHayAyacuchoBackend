package com.quehay.publicidad;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Cobro de un abono. periodoHasta = el vigenteHasta que dejó este pago en el comercio. */
@Entity
@Table(name = "pago")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pago {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "comercio_id", nullable = false)
	private Comercio comercio;

	/** Pesos enteros. */
	@Column(nullable = false)
	private int monto;

	@Column(nullable = false)
	private LocalDate fecha;

	@Column(name = "periodo_hasta", nullable = false)
	private LocalDate periodoHasta;

	@CreationTimestamp
	@Column(name = "creado_en", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	public Pago(Comercio comercio, int monto, LocalDate fecha, LocalDate periodoHasta) {
		this.comercio = comercio;
		this.monto = monto;
		this.fecha = fecha;
		this.periodoHasta = periodoHasta;
	}
}
