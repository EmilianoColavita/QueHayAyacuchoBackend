package com.quehay.organizador;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrganizadorRepository extends JpaRepository<Organizador, Long> {

	/** Por Instagram ya normalizado (usuario solo, minúsculas). Usa el índice ix_organizador_instagram. */
	@Query("select o from Organizador o where lower(o.instagram) = :instagram order by o.id")
	List<Organizador> buscarPorInstagram(String instagram);

	/** Por email ya normalizado (minúsculas, sin espacios). Usa el índice ix_organizador_email. */
	@Query("select o from Organizador o where lower(o.email) = :email order by o.id")
	List<Organizador> buscarPorEmail(String email);
}
