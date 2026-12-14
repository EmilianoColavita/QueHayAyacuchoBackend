package com.quehay.organizador;

import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.Instagram;
import com.quehay.common.Textos;

import lombok.RequiredArgsConstructor;

/**
 * Organizadores de eventos. Una misma marca que publica varias veces tiene que quedar como un solo
 * organizador, así que antes de crear uno se busca si ya existe.
 */
@Service
@RequiredArgsConstructor
public class OrganizadorService {

	private final OrganizadorRepository organizadores;

	/**
	 * Devuelve un organizador existente o crea uno nuevo, en este orden:
	 * <ol>
	 * <li>mismo Instagram (normalizado: usuario solo, sin @ ni URL, minúsculas);</li>
	 * <li>mismo email (minúsculas, sin espacios) <b>y</b> mismo nombre (minúsculas, sin acentos,
	 * espacios colapsados);</li>
	 * <li>si nada coincide, uno nuevo con estos datos.</li>
	 * </ol>
	 * Los datos vienen de una propuesta anónima y sin verificar: si se reutiliza un organizador,
	 * <b>no</b> se modifica ninguno de sus datos.
	 *
	 * @param instagram usuario de Instagram tal como lo escribió la persona (se normaliza acá)
	 * @throws IllegalArgumentException si el Instagram no es un usuario válido
	 */
	@Transactional
	public Organizador obtenerOCrear(String nombre, String instagram, String email) {
		String instagramNormalizado = Instagram.normalizar(instagram).orElse(null);
		String emailNormalizado = Textos.normalizarEmail(email);
		String nombreNormalizado = Textos.normalizarNombre(nombre);

		return buscarPorInstagram(instagramNormalizado)
				.or(() -> buscarPorEmailYNombre(emailNormalizado, nombreNormalizado))
				.orElseGet(() -> {
					Organizador nuevo = new Organizador(nombre.strip().replaceAll("\\s+", " "));
					nuevo.setInstagram(instagramNormalizado);
					nuevo.setEmail(emailNormalizado);
					return organizadores.save(nuevo);
				});
	}

	private Optional<Organizador> buscarPorInstagram(String instagram) {
		if (instagram == null) {
			return Optional.empty();
		}
		return organizadores.buscarPorInstagram(instagram).stream().findFirst();
	}

	private Optional<Organizador> buscarPorEmailYNombre(String email, String nombre) {
		if (email == null || nombre == null) {
			return Optional.empty();
		}
		return organizadores.buscarPorEmail(email).stream()
				.filter(o -> Objects.equals(Textos.normalizarNombre(o.getNombre()), nombre))
				.findFirst();
	}
}
