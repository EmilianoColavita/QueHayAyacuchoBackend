package com.quehay.noticia;

import java.time.OffsetDateTime;

import com.quehay.common.EstadoPublicacion;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "noticia")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Noticia {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 200)
	private String titulo;

	@Column(nullable = false, unique = true, length = 230)
	private String slug;

	@Column(length = 500)
	private String resumen;

	@Column(columnDefinition = "text")
	private String contenido;

	@Column(name = "imagen_url", length = 500)
	private String imagenUrl;

	@Column(name = "publicada_en")
	private OffsetDateTime publicadaEn;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EstadoPublicacion estado = EstadoPublicacion.PENDIENTE;

	@UpdateTimestamp
	@Column(name = "actualizado_en", nullable = false)
	private OffsetDateTime actualizadoEn;

	public Noticia(String titulo, String slug) {
		this.titulo = titulo;
		this.slug = slug;
	}
}
