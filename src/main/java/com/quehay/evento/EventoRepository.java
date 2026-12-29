package com.quehay.evento;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import com.quehay.common.EstadoPublicacion;
import com.quehay.common.SlugActualizado;

public interface EventoRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {

	Optional<Evento> findBySlug(String slug);

	boolean existsBySlug(String slug);

	/** Listado con categoría y lugar en la misma consulta (evita N+1). */
	@Override
	@EntityGraph(attributePaths = { "categoria", "lugar" })
	Page<Evento> findAll(Specification<Evento> spec, Pageable pageable);

	@EntityGraph(attributePaths = { "categoria", "lugar", "organizador" })
	Optional<Evento> findBySlugAndEstado(String slug, EstadoPublicacion estado);

	// ---------- panel de admin (cualquier estado, con todas las relaciones) ----------

	@EntityGraph(attributePaths = { "categoria", "lugar", "organizador" })
	Page<Evento> findByEstado(EstadoPublicacion estado, Pageable pageable);

	@EntityGraph(attributePaths = { "categoria", "lugar", "organizador" })
	@Query("select e from Evento e")
	Page<Evento> findTodos(Pageable pageable);

	@EntityGraph(attributePaths = { "categoria", "lugar", "organizador" })
	Optional<Evento> findConRelacionesById(Long id);

	/**
	 * Otros eventos con destacado vigente (sin vencimiento o con vencimiento futuro), salvo los del estado
	 * excluido, que todavía no terminaron al empezar el día indicado. Para el cupo de destacados por día.
	 */
	@Query("""
			select e from Evento e
			where e.id <> :id
			  and e.destacado = true
			  and (e.destacadoHasta is null or e.destacadoHasta > :ahora)
			  and e.estado <> :excluido
			  and coalesce(e.fechaFin, e.fechaInicio) >= :desde
			""")
	List<Evento> findDestacadosVigentesDesde(Long id, EstadoPublicacion excluido, OffsetDateTime ahora,
			OffsetDateTime desde);

	boolean existsByLugarId(Long lugarId);

	long countByCategoriaId(Long categoriaId);

	/** Eventos de un lugar que todavía no terminaron, ordenados por fecha. */
	@EntityGraph(attributePaths = { "categoria", "lugar" })
	@Query("""
			select e from Evento e
			where e.lugar.id = :lugarId
			  and e.estado = :estado
			  and coalesce(e.fechaFin, e.fechaInicio) >= :ahora
			order by e.fechaInicio asc, e.id asc
			""")
	List<Evento> findProximosPorLugar(Long lugarId, EstadoPublicacion estado, OffsetDateTime ahora,
			Pageable pageable);

	@Query("""
			select e.lugar.id as lugarId, count(e) as cantidad from Evento e
			where e.lugar is not null
			  and e.estado = :estado
			  and coalesce(e.fechaFin, e.fechaInicio) >= :ahora
			group by e.lugar.id
			""")
	List<ConteoPorLugar> contarProximosPorLugar(EstadoPublicacion estado, OffsetDateTime ahora);

	/** Slug + última modificación de los eventos publicados (incluye pasados), para el sitemap. */
	@Query("""
			select e.slug as slug, e.actualizadoEn as actualizadoEn from Evento e
			where e.estado = :estado
			order by e.actualizadoEn desc
			""")
	List<SlugActualizado> findParaSitemap(EstadoPublicacion estado);

	interface ConteoPorLugar {
		Long getLugarId();

		Long getCantidad();
	}
}
