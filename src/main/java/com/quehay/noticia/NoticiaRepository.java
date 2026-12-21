package com.quehay.noticia;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.SlugActualizado;

public interface NoticiaRepository extends JpaRepository<Noticia, Long> {

	Optional<Noticia> findBySlug(String slug);

	boolean existsBySlug(String slug);

	/** Publicadas y con fecha de publicación ya alcanzada (permite programar noticias a futuro). */
	Page<Noticia> findByEstadoAndPublicadaEnLessThanEqual(EstadoPublicacion estado, OffsetDateTime ahora,
			Pageable pageable);

	@Query("""
			select n.slug as slug, n.actualizadoEn as actualizadoEn from Noticia n
			where n.estado = :estado and n.publicadaEn <= :ahora
			order by n.actualizadoEn desc
			""")
	List<SlugActualizado> findParaSitemap(EstadoPublicacion estado, OffsetDateTime ahora);

	Page<Noticia> findByEstado(EstadoPublicacion estado, Pageable pageable);

	Optional<Noticia> findBySlugAndEstadoAndPublicadaEnLessThanEqual(String slug, EstadoPublicacion estado,
			OffsetDateTime ahora);
}
