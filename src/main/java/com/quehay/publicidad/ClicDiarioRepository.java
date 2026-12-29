package com.quehay.publicidad;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ClicDiarioRepository extends JpaRepository<ClicDiario, ClicDiario.Id> {

	/** Suma un clic al contador del día: upsert atómico (no se pierden clics concurrentes). */
	@Modifying
	@Query(value = """
			INSERT INTO clic_diario (comercio_id, fecha, clics) VALUES (:comercioId, :fecha, 1)
			ON CONFLICT (comercio_id, fecha) DO UPDATE SET clics = clic_diario.clics + 1
			""", nativeQuery = true)
	void sumarClic(Long comercioId, LocalDate fecha);

	@Query("""
			select c from ClicDiario c
			where c.id.comercioId = :comercioId and c.id.fecha between :desde and :hasta
			order by c.id.fecha asc
			""")
	List<ClicDiario> findEntre(Long comercioId, LocalDate desde, LocalDate hasta);
}
