package com.quehay.organizador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrganizadorServiceTest {

	private OrganizadorRepository repo;
	private OrganizadorService service;

	@BeforeEach
	void setUp() {
		repo = mock(OrganizadorRepository.class);
		service = new OrganizadorService(repo);
		when(repo.save(any(Organizador.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void reutilizaPorInstagramNormalizado() {
		Organizador existente = organizador("Marca", "marca", "marca@example.com");
		when(repo.buscarPorInstagram("marca")).thenReturn(List.of(existente));

		assertThat(service.obtenerOCrear("Otro nombre", "@Marca", "otro@example.com")).isSameAs(existente);
		assertThat(service.obtenerOCrear("Otro nombre", "https://www.instagram.com/MARCA/?igsh=x", null))
				.isSameAs(existente);
		verify(repo, never()).save(any());
	}

	@Test
	void sinInstagramReutilizaPorEmailYNombre() {
		Organizador existente = organizador("Peña Los Amigos", null, "pena@example.com");
		when(repo.buscarPorEmail("pena@example.com")).thenReturn(List.of(existente));

		assertThat(service.obtenerOCrear("  pena   los AMIGOS ", null, " Pena@Example.com")).isSameAs(existente);
		verify(repo, never()).buscarPorInstagram(anyString());
		verify(repo, never()).save(any());
	}

	@Test
	void siElInstagramNoCoincideProbaPorEmailYNombre() {
		Organizador existente = organizador("Peña Los Amigos", "otra", "pena@example.com");
		when(repo.buscarPorEmail("pena@example.com")).thenReturn(List.of(existente));

		assertThat(service.obtenerOCrear("Peña Los Amigos", "nueva", "pena@example.com")).isSameAs(existente);
	}

	@Test
	void mismoEmailConOtroNombreCreaUnoNuevo() {
		Organizador existente = organizador("Peña Los Amigos", null, "pena@example.com");
		when(repo.buscarPorEmail("pena@example.com")).thenReturn(List.of(existente));

		Organizador nuevo = service.obtenerOCrear("Otra Marca", "@OtraMarca", " PENA@example.com ");

		assertThat(nuevo).isNotSameAs(existente);
		assertThat(nuevo.getNombre()).isEqualTo("Otra Marca");
		assertThat(nuevo.getInstagram()).isEqualTo("otramarca");
		assertThat(nuevo.getEmail()).isEqualTo("pena@example.com");
		verify(repo).save(nuevo);
	}

	@Test
	void alReutilizarNoModificaNada() {
		Organizador existente = organizador("Marca", "marca", "marca@example.com");
		existente.setTelefono("2296 000000");
		when(repo.buscarPorInstagram("marca")).thenReturn(List.of(existente));

		service.obtenerOCrear("Nombre Trucho", "marca", "trucho@example.com");

		assertThat(existente.getNombre()).isEqualTo("Marca");
		assertThat(existente.getEmail()).isEqualTo("marca@example.com");
		assertThat(existente.getTelefono()).isEqualTo("2296 000000");
		assertThat(existente.getInstagram()).isEqualTo("marca");
	}

	@Test
	void instagramInvalidoFalla() {
		assertThatThrownBy(() -> service.obtenerOCrear("X", "con espacios", null))
				.isInstanceOf(IllegalArgumentException.class);
	}

	private static Organizador organizador(String nombre, String instagram, String email) {
		Organizador o = new Organizador(nombre);
		o.setInstagram(instagram);
		o.setEmail(email);
		return o;
	}
}
