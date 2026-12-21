package com.quehay.categoria;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.categoria.dto.CategoriaAdmin;
import com.quehay.categoria.dto.CategoriaAdminRequest;
import com.quehay.common.ConflictoException;
import com.quehay.common.DatosInvalidosException;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.common.Slugs;
import com.quehay.evento.EventoRepository;

import lombok.RequiredArgsConstructor;

/** Categorías desde el panel de admin. El orden es el de alta (el mismo de GET /categorias). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaAdminService {

	private final CategoriaRepository categorias;
	private final EventoRepository eventos;

	public List<CategoriaAdmin> listar() {
		return categorias.findAllByOrderByIdAsc().stream().map(this::aAdmin).toList();
	}

	public CategoriaAdmin obtener(Long id) {
		return aAdmin(buscar(id));
	}

	@Transactional
	public CategoriaAdmin crear(CategoriaAdminRequest datos) {
		String nombre = nombre(datos.nombre(), null);
		Categoria categoria = new Categoria(nombre, Slugs.slugUnico(nombre, categorias::existsBySlug),
				textoONulo(datos.icono()));
		return aAdmin(categorias.saveAndFlush(categoria));
	}

	/** Reemplaza nombre e ícono. El slug no cambia (lo usan los links y filtros del front). */
	@Transactional
	public CategoriaAdmin actualizar(Long id, CategoriaAdminRequest datos) {
		Categoria categoria = buscar(id);
		categoria.setNombre(nombre(datos.nombre(), id));
		categoria.setIcono(textoONulo(datos.icono()));
		return aAdmin(categorias.saveAndFlush(categoria));
	}

	/** Solo se puede borrar una categoría sin eventos (en cualquier estado): el evento exige categoría. */
	@Transactional
	public void borrar(Long id) {
		Categoria categoria = buscar(id);
		if (eventos.countByCategoriaId(id) > 0) {
			throw new ConflictoException("categoria",
					"La categoría tiene eventos: pasalos a otra categoría antes de borrarla");
		}
		categorias.delete(categoria);
	}

	private CategoriaAdmin aAdmin(Categoria c) {
		return CategoriaAdmin.de(c, eventos.countByCategoriaId(c.getId()));
	}

	private Categoria buscar(Long id) {
		return categorias.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + id));
	}

	/**
	 * Nombre limpio. Dos categorías no pueden llamarse igual (ignorando tildes y mayúsculas): se compara el slug
	 * que generaría el nombre contra los slugs de las demás.
	 */
	private String nombre(String nombre, Long idPropio) {
		String limpio = nombre.strip();
		String slug;
		try {
			slug = Slugs.slugify(limpio);
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException("nombre", "El nombre tiene que tener letras o números");
		}
		categorias.findBySlug(slug)
				.filter(otra -> !otra.getId().equals(idPropio))
				.ifPresent(otra -> {
					throw new ConflictoException("nombre", "Ya existe la categoría '%s'".formatted(otra.getNombre()));
				});
		return limpio;
	}

	private static String textoONulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}
}
