package com.quehay.lugar;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.common.ConflictoException;
import com.quehay.common.DatosInvalidosException;
import com.quehay.common.Instagram;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.common.Slugs;
import com.quehay.evento.EventoRepository;
import com.quehay.lugar.dto.LugarAdmin;
import com.quehay.lugar.dto.LugarAdminRequest;
import com.quehay.media.MediaProperties;

import lombok.RequiredArgsConstructor;

/** Lugares desde el panel de admin: todos, tengan o no eventos publicados. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LugarAdminService {

	private final LugarRepository lugares;
	private final EventoRepository eventos;
	private final MediaProperties media;

	public List<LugarAdmin> listar() {
		return lugares.findAllByOrderByNombreAsc().stream().map(LugarAdmin::de).toList();
	}

	public LugarAdmin obtener(Long id) {
		return LugarAdmin.de(buscar(id));
	}

	@Transactional
	public LugarAdmin crear(LugarAdminRequest datos) {
		String nombre = nombre(datos.nombre());
		Lugar lugar = new Lugar(nombre, Slugs.slugUnico(nombre, lugares::existsBySlug));
		aplicar(lugar, datos);
		return LugarAdmin.de(lugares.saveAndFlush(lugar));
	}

	/** Reemplaza los datos editables. El slug no cambia. */
	@Transactional
	public LugarAdmin actualizar(Long id, LugarAdminRequest datos) {
		Lugar lugar = buscar(id);
		lugar.setNombre(nombre(datos.nombre()));
		aplicar(lugar, datos);
		return LugarAdmin.de(lugares.saveAndFlush(lugar));
	}

	/** Solo se puede borrar un lugar sin eventos (en cualquier estado): si no, se perderían sus datos. */
	@Transactional
	public void borrar(Long id) {
		Lugar lugar = buscar(id);
		if (eventos.existsByLugarId(id)) {
			throw new ConflictoException("lugar", "El lugar tiene eventos: reasignalos o borralos antes de borrarlo");
		}
		lugares.delete(lugar);
	}

	private void aplicar(Lugar lugar, LugarAdminRequest datos) {
		String placeId = textoONulo(datos.googlePlaceId());
		if (placeId != null) {
			lugares.findByGooglePlaceId(placeId)
					.filter(otro -> !otro.getId().equals(lugar.getId()))
					.ifPresent(otro -> {
						throw new ConflictoException("googlePlaceId",
								"Ese lugar de Google Maps ya está cargado como '%s'".formatted(otro.getNombre()));
					});
		}
		String imagenUrl = textoONulo(datos.imagenUrl());
		if (imagenUrl != null && !media.esUrlPropia(imagenUrl)) {
			throw new DatosInvalidosException("imagenUrl", "La imagen tiene que subirse con POST /admin/media");
		}
		String instagram;
		try {
			instagram = Instagram.normalizar(datos.instagram()).orElse(null);
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException("instagram", e.getMessage());
		}
		lugar.setDescripcion(textoONulo(datos.descripcion()));
		lugar.setDireccion(textoONulo(datos.direccion()));
		lugar.setLatitud(datos.latitud());
		lugar.setLongitud(datos.longitud());
		lugar.setImagenUrl(imagenUrl);
		lugar.setInstagram(instagram);
		lugar.setGooglePlaceId(placeId);
		lugar.setGoogleMapsUrl(textoONulo(datos.googleMapsUrl()));
	}

	private Lugar buscar(Long id) {
		return lugares.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("No existe el lugar " + id));
	}

	private static String nombre(String nombre) {
		String limpio = nombre.strip();
		try {
			Slugs.slugify(limpio);
		} catch (IllegalArgumentException e) {
			throw new DatosInvalidosException("nombre", "El nombre tiene que tener letras o números");
		}
		return limpio;
	}

	private static String textoONulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}
}
