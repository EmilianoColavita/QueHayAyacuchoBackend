package com.quehay.publicidad;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ComercioRepository extends JpaRepository<Comercio, Long> {

	/** Anuncios que se muestran hoy en un espacio, con sus categorías. */
	@EntityGraph(attributePaths = "categorias")
	@Query("""
			select c from Comercio c
			where c.espacio = :espacio
			  and c.activo = true
			  and c.vigenteDesde <= :hoy
			  and c.vigenteHasta >= :hoy
			order by c.vigenteDesde asc, c.id asc
			""")
	List<Comercio> findVigentes(Espacio espacio, LocalDate hoy);

	@Query("""
			select c from Comercio c
			where c.id = :id
			  and c.activo = true
			  and c.vigenteDesde <= :hoy
			  and c.vigenteHasta >= :hoy
			""")
	Optional<Comercio> findVigente(Long id, LocalDate hoy);

	@EntityGraph(attributePaths = "categorias")
	@Query("select c from Comercio c order by c.nombre asc, c.id asc")
	List<Comercio> findTodos();

	@EntityGraph(attributePaths = "categorias")
	@Query("select c from Comercio c where c.espacio = :espacio order by c.nombre asc, c.id asc")
	List<Comercio> findPorEspacio(Espacio espacio);

	@EntityGraph(attributePaths = "categorias")
	Optional<Comercio> findConCategoriasById(Long id);

	/** Comercios activos cuyo abono vence hasta ese día (incluye los ya vencidos), los más urgentes primero. */
	@EntityGraph(attributePaths = "categorias")
	@Query("""
			select c from Comercio c
			where c.activo = true
			  and c.vigenteHasta is not null
			  and c.vigenteHasta <= :limite
			order by c.vigenteHasta asc, c.nombre asc, c.id asc
			""")
	List<Comercio> findQueVencenHasta(LocalDate limite);
}
