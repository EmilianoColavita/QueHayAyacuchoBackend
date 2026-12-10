package com.quehay.lugar;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.SlugActualizado;

public interface LugarRepository extends JpaRepository<Lugar, Long> {

	Optional<Lugar> findBySlug(String slug);

	boolean existsBySlug(String slug);

	Optional<Lugar> findByGooglePlaceId(String googlePlaceId);

	List<Lugar> findAllByOrderByNombreAsc();

	/** Lugares con al menos un evento en el estado dado (para la API pública: PUBLICADO). */
	@Query("""
			select l from Lugar l
			where exists (select 1 from Evento e where e.lugar = l and e.estado = :estado)
			order by l.nombre asc
			""")
	List<Lugar> findConEventos(EstadoPublicacion estado);

	@Query("""
			select l.slug as slug, l.actualizadoEn as actualizadoEn from Lugar l
			where exists (select 1 from Evento e where e.lugar = l and e.estado = :estado)
			order by l.actualizadoEn desc
			""")
	List<SlugActualizado> findParaSitemap(EstadoPublicacion estado);

	@Query("""
			select l from Lugar l
			where l.slug = :slug
			  and exists (select 1 from Evento e where e.lugar = l and e.estado = :estado)
			""")
	Optional<Lugar> findBySlugConEventos(String slug, EstadoPublicacion estado);
}
