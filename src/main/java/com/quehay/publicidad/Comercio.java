package com.quehay.publicidad;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.quehay.categoria.Categoria;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Comercio que paga un abono mensual por un espacio publicitario. Su anuncio se muestra mientras esté
 * activo y hoy caiga entre vigenteDesde y vigenteHasta (ambos inclusive, hora de Ayacucho).
 */
@Entity
@Table(name = "comercio")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comercio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 150)
	private String nombre;

	@Column(nullable = false, length = 80)
	private String rubro;

	/** Texto corto del anuncio. */
	@Column(nullable = false, length = 60)
	private String texto;

	@Enumerated(EnumType.STRING)
	@Column(name = "destino_tipo", nullable = false, length = 20)
	private DestinoTipo destinoTipo;

	/** URL a la que lleva el clic. Nunca se expone en la API pública (sale solo por POST /anuncios/{id}/clic). */
	@Column(name = "destino_url", nullable = false, length = 500)
	private String destinoUrl;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private Espacio espacio;

	/** Categorías a las que apunta. Vacío = anuncio general. */
	@ManyToMany
	@JoinTable(name = "comercio_categoria",
			joinColumns = @JoinColumn(name = "comercio_id"),
			inverseJoinColumns = @JoinColumn(name = "categoria_id"))
	private Set<Categoria> categorias = new LinkedHashSet<>();

	@Column(name = "logo_url", length = 500)
	private String logoUrl;

	@Column(name = "imagen_url", length = 500)
	private String imagenUrl;

	/** Pesos enteros por mes. */
	@Column(name = "abono_mensual", nullable = false)
	private int abonoMensual;

	@Column(name = "vigente_desde", nullable = false)
	private LocalDate vigenteDesde;

	/** Último día pago (inclusive). Null = todavía no se cobró nada. */
	@Column(name = "vigente_hasta")
	private LocalDate vigenteHasta;

	/** El período actual no se cobra (primer mes bonificado). */
	@Column(nullable = false)
	private boolean bonificado;

	@Column(nullable = false)
	private boolean activo = true;

	@Column(columnDefinition = "text")
	private String notas;

	@CreationTimestamp
	@Column(name = "creado_en", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@UpdateTimestamp
	@Column(name = "actualizado_en", nullable = false)
	private OffsetDateTime actualizadoEn;

	public Comercio(String nombre, Espacio espacio) {
		this.nombre = nombre;
		this.espacio = espacio;
	}

	/** El anuncio se muestra hoy. */
	public boolean isVigente(LocalDate hoy) {
		return activo && !vigenteDesde.isAfter(hoy) && vigenteHasta != null && !vigenteHasta.isBefore(hoy);
	}

	public boolean isGeneral() {
		return categorias.isEmpty();
	}

	public boolean apuntaA(String categoriaSlug) {
		return categorias.stream().anyMatch(c -> c.getSlug().equals(categoriaSlug));
	}
}
