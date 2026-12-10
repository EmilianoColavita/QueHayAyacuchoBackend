package com.quehay.noticia;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.quehay.common.EstadoPublicacion;

public interface NoticiaRepository extends JpaRepository<Noticia, Long> {

	Optional<Noticia> findBySlug(String slug);

	boolean existsBySlug(String slug);

	/** Publicadas y con fecha de publicación ya alcanzada (permite programar noticias a futuro). */
	Page<Noticia> findByEstadoAndPublicadaEnLessThanEqual(EstadoPublicacion estado, OffsetDateTime ahora,
			Pageable pageable);

	Optional<Noticia> findBySlugAndEstadoAndPublicadaEnLessThanEqual(String slug, EstadoPublicacion estado,
			OffsetDateTime ahora);
}
