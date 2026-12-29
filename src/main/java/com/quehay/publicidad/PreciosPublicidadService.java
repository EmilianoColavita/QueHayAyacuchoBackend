package com.quehay.publicidad;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.publicidad.dto.Precios;

import lombok.RequiredArgsConstructor;

/** Precios de la publicidad y cupo de eventos destacados por día (fila única de precios_publicidad). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PreciosPublicidadService {

	private final PreciosPublicidadRepository repo;

	public Precios obtener() {
		return Precios.de(fila());
	}

	PreciosPublicidad fila() {
		return repo.findById(PreciosPublicidad.ID)
				.orElseThrow(() -> new IllegalStateException("Falta la fila de precios_publicidad (V7)"));
	}

	@Transactional
	public Precios actualizar(Precios datos) {
		PreciosPublicidad p = bloquear();
		p.setDestacadoArriba(datos.destacadoArriba());
		p.setEntreEventos(datos.entreEventos());
		p.setVidriera(datos.vidriera());
		p.setEventoDestacado(datos.eventoDestacado());
		p.setPrimerMesBonificado(datos.primerMesBonificado());
		p.setCupoDestacadosPorDia(datos.cupoDestacadosPorDia());
		return Precios.de(repo.saveAndFlush(p));
	}

	/**
	 * Cupo de destacados por día, bloqueando la fila de precios hasta el fin de la transacción que llama:
	 * así dos cambios de destacado simultáneos se cuentan uno después del otro.
	 */
	@Transactional
	public int cupoDestacadosPorDiaBloqueando() {
		return bloquear().getCupoDestacadosPorDia();
	}

	private PreciosPublicidad bloquear() {
		return repo.findParaActualizar()
				.orElseThrow(() -> new IllegalStateException("Falta la fila de precios_publicidad (V7)"));
	}
}
