package com.quehay.lugar;

import java.time.OffsetDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "lugar")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lugar {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 150)
	private String nombre;

	@Column(nullable = false, unique = true, length = 180)
	private String slug;

	@Column(columnDefinition = "text")
	private String descripcion;

	private String direccion;

	private Double latitud;

	private Double longitud;

	@Column(name = "imagen_url", length = 500)
	private String imagenUrl;

	@Column(length = 100)
	private String instagram;

	/** Place ID de Google Maps (único). Null si el lugar se cargó a mano. */
	@Column(name = "google_place_id", unique = true)
	private String googlePlaceId;

	/** Link para abrir el lugar en Google Maps. */
	@Column(name = "google_maps_url", length = 500)
	private String googleMapsUrl;

	@UpdateTimestamp
	@Column(name = "actualizado_en", nullable = false)
	private OffsetDateTime actualizadoEn;

	public Lugar(String nombre, String slug) {
		this.nombre = nombre;
		this.slug = slug;
	}
}
