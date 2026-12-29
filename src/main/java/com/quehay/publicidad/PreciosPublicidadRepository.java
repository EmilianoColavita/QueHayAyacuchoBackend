package com.quehay.publicidad;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface PreciosPublicidadRepository extends JpaRepository<PreciosPublicidad, Short> {

	/**
	 * La fila de precios bloqueada hasta el fin de la transacción. Serializa los cambios de destacado
	 * para que dos admins a la vez no superen el cupo por día.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from PreciosPublicidad p where p.id = " + PreciosPublicidad.ID)
	Optional<PreciosPublicidad> findParaActualizar();
}
