package com.quehay.evento;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.quehay.categoria.Categoria;
import com.quehay.common.EstadoPublicacion;
import com.quehay.lugar.Lugar;
import com.quehay.organizador.Organizador;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import lombok.Setter;

@Entity
@Table(name = "evento")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Evento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 200)
	private String titulo;

	@Column(nullable = false, unique = true, length = 230)
	private String slug;

	@Column(columnDefinition = "text")
	private String descripcion;

	@Column(name = "fecha_inicio", nullable = false)
	private OffsetDateTime fechaInicio;

	@Column(name = "fecha_fin")
	private OffsetDateTime fechaFin;

	/** Se conoce el día pero no la hora: fechaInicio 00:00 y fechaFin 23:59 de ese día. */
	@Column(name = "hora_a_confirmar", nullable = false)
	private boolean horaAConfirmar;

	/** Columna generada por Postgres: dura más de 24 h. Solo lectura. */
	@Setter(AccessLevel.NONE)
	@Column(name = "multi_dia", insertable = false, updatable = false)
	private Boolean multiDia;

	@Column(precision = 12, scale = 2)
	private BigDecimal precio;

	@Column(nullable = false)
	private boolean gratis;

	@Column(name = "link_entradas", length = 500)
	private String linkEntradas;

	@Column(name = "imagen_url", length = 500)
	private String imagenUrl;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EstadoPublicacion estado = EstadoPublicacion.PENDIENTE;

	@Column(nullable = false)
	private boolean destacado;

	@Column(name = "destacado_hasta")
	private OffsetDateTime destacadoHasta;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrigenEvento origen;

	/** Id externo del origen (p. ej. id del post de Instagram). */
	@Column(name = "origen_ref")
	private String origenRef;

	/** Email de contacto del que propuso el evento. Nunca se expone en la API pública. */
	@Column(name = "contacto_email")
	private String contactoEmail;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "lugar_id")
	private Lugar lugar;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "categoria_id", nullable = false)
	private Categoria categoria;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "organizador_id")
	private Organizador organizador;

	@CreationTimestamp
	@Column(name = "creado_en", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@UpdateTimestamp
	@Column(name = "actualizado_en", nullable = false)
	private OffsetDateTime actualizadoEn;

	public Evento(String titulo, String slug, OffsetDateTime fechaInicio, Categoria categoria, OrigenEvento origen) {
		this.titulo = titulo;
		this.slug = slug;
		this.fechaInicio = fechaInicio;
		this.categoria = categoria;
		this.origen = origen;
	}

	/** Destacado vigente: marcado y (sin vencimiento o con vencimiento futuro). */
	public boolean isDestacadoVigente(OffsetDateTime ahora) {
		return destacado && (destacadoHasta == null || destacadoHasta.isAfter(ahora));
	}
}
