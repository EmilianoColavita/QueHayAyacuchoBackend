package com.quehay.publicidad;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.categoria.Categoria;
import com.quehay.categoria.CategoriaRepository;
import com.quehay.common.DatosInvalidosException;
import com.quehay.common.Instagram;
import com.quehay.common.RecursoNoEncontradoException;
import com.quehay.media.MediaProperties;
import com.quehay.publicidad.dto.ClicDia;
import com.quehay.publicidad.dto.ClicsComercio;
import com.quehay.publicidad.dto.ComercioAdmin;
import com.quehay.publicidad.dto.ComercioAdminRequest;
import com.quehay.publicidad.dto.PagoAdmin;
import com.quehay.publicidad.dto.PagoRequest;

import lombok.RequiredArgsConstructor;

/** Comercios con abono de publicidad desde el panel: alta, edición, baja, cobros y clics. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComercioAdminService {

	/** Rango por defecto de GET /clics cuando no se manda desde. */
	static final int DIAS_CLICS_POR_DEFECTO = 30;
	/** Rango máximo de GET /clics. */
	static final int DIAS_CLICS_MAXIMO = 366;

	private static final Pattern URL = Pattern.compile("^https?://\\S+$", Pattern.CASE_INSENSITIVE);
	private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9 ()\\-.]{6,25}$");

	private final ComercioRepository comercios;
	private final PagoRepository pagos;
	private final ClicDiarioRepository clics;
	private final CategoriaRepository categorias;
	private final PreciosPublicidadService precios;
	private final MediaProperties media;
	private final Clock clock;

	public List<ComercioAdmin> listar(Espacio espacio) {
		List<Comercio> lista = espacio == null ? comercios.findTodos() : comercios.findPorEspacio(espacio);
		LocalDate hoy = hoy();
		return lista.stream().map(c -> ComercioAdmin.de(c, hoy)).toList();
	}

	public ComercioAdmin obtener(Long id) {
		return ComercioAdmin.de(buscar(id), hoy());
	}

	@Transactional
	public ComercioAdmin crear(ComercioAdminRequest datos) {
		Comercio comercio = new Comercio(datos.nombre().strip(), datos.espacio());
		aplicar(comercio, datos);
		LocalDate desde = comercio.getVigenteDesde();
		if (datos.vigenteHasta() == null && comercio.isBonificado()) {
			// primer mes bonificado: se muestra un mes sin cobrar
			comercio.setVigenteHasta(desde.plusMonths(1).minusDays(1));
		}
		return ComercioAdmin.de(comercios.saveAndFlush(comercio), hoy());
	}

	/** Reemplaza todos los datos (vigenteHasta incluido: null = sin vigencia). */
	@Transactional
	public ComercioAdmin actualizar(Long id, ComercioAdminRequest datos) {
		Comercio comercio = buscar(id);
		comercio.setNombre(datos.nombre().strip());
		comercio.setEspacio(datos.espacio());
		aplicar(comercio, datos);
		return ComercioAdmin.de(comercios.saveAndFlush(comercio), hoy());
	}

	/** Borra el comercio con sus pagos y clics. Para dejar de mostrarlo sin perder la historia: activo = false. */
	@Transactional
	public void borrar(Long id) {
		comercios.delete(buscar(id));
	}

	public List<PagoAdmin> pagos(Long id) {
		buscar(id);
		return pagos.findByComercioIdOrderByFechaDescIdDesc(id).stream().map(PagoAdmin::de).toList();
	}

	/**
	 * Botón "Cobrado": registra el pago y extiende la vigencia un mes. Si el abono sigue vigente (o todavía
	 * no empezó) se suma un mes a vigenteHasta; si ya venció o nunca se cobró, el mes arranca hoy (o en
	 * vigenteDesde si es futuro). El período pago deja de ser bonificado.
	 */
	@Transactional
	public PagoAdmin registrarPago(Long id, PagoRequest datos) {
		Comercio comercio = buscar(id);
		LocalDate hoy = hoy();
		LocalDate hasta = comercio.getVigenteHasta();
		LocalDate nuevoHasta;
		if (hasta != null && !hasta.isBefore(hoy)) {
			nuevoHasta = hasta.plusMonths(1);
		} else {
			LocalDate inicio = comercio.getVigenteDesde().isAfter(hoy) ? comercio.getVigenteDesde() : hoy;
			nuevoHasta = inicio.plusMonths(1).minusDays(1);
		}
		comercio.setVigenteHasta(nuevoHasta);
		comercio.setBonificado(false);
		comercios.save(comercio);

		int monto = datos == null || datos.monto() == null ? comercio.getAbonoMensual() : datos.monto();
		LocalDate fecha = datos == null || datos.fecha() == null ? hoy : datos.fecha();
		return PagoAdmin.de(pagos.saveAndFlush(new Pago(comercio, monto, fecha, nuevoHasta)));
	}

	/** Clics por día en [desde, hasta] (con 0 los días sin clics). Por defecto, los últimos 30 días. */
	public ClicsComercio clics(Long id, LocalDate desde, LocalDate hasta) {
		buscar(id);
		LocalDate fin = hasta != null ? hasta : hoy();
		LocalDate inicio = desde != null ? desde : fin.minusDays(DIAS_CLICS_POR_DEFECTO - 1L);
		if (inicio.isAfter(fin)) {
			throw new DatosInvalidosException("desde", "La fecha desde no puede ser posterior a hasta");
		}
		if (ChronoUnit.DAYS.between(inicio, fin) >= DIAS_CLICS_MAXIMO) {
			throw new DatosInvalidosException("desde", "El rango no puede superar los %d días".formatted(DIAS_CLICS_MAXIMO));
		}
		Map<LocalDate, Integer> porDia = clics.findEntre(id, inicio, fin).stream()
				.collect(Collectors.toMap(c -> c.getId().getFecha(), ClicDiario::getClics));
		List<ClicDia> dias = new ArrayList<>();
		long total = 0;
		for (LocalDate d = inicio; !d.isAfter(fin); d = d.plusDays(1)) {
			int cantidad = porDia.getOrDefault(d, 0);
			total += cantidad;
			dias.add(new ClicDia(d, cantidad));
		}
		return new ClicsComercio(inicio, fin, total, dias);
	}

	/** Comercios activos cuyo abono vence en los próximos `dias` días, incluidos los ya vencidos. */
	public List<ComercioAdmin> proximosCobros(int dias) {
		LocalDate hoy = hoy();
		return comercios.findQueVencenHasta(hoy.plusDays(dias)).stream().map(c -> ComercioAdmin.de(c, hoy)).toList();
	}

	private void aplicar(Comercio comercio, ComercioAdminRequest datos) {
		comercio.setRubro(datos.rubro().strip());
		comercio.setTexto(datos.texto().strip());
		comercio.setDestinoTipo(datos.destinoTipo());
		comercio.setDestinoUrl(destino(datos.destinoTipo(), datos.destinoUrl()));
		comercio.setCategorias(categorias(datos.categorias()));
		comercio.setLogoUrl(imagenUrl("logoUrl", datos.logoUrl()));
		comercio.setImagenUrl(imagenUrl("imagenUrl", datos.imagenUrl()));
		comercio.setAbonoMensual(datos.abonoMensual() != null ? datos.abonoMensual()
				: precios.fila().precioDe(datos.espacio()));
		LocalDate desde = datos.vigenteDesde() != null ? datos.vigenteDesde() : hoy();
		if (datos.vigenteHasta() != null && datos.vigenteHasta().isBefore(desde)) {
			throw new DatosInvalidosException("vigenteHasta", "La vigencia no puede terminar antes de empezar");
		}
		comercio.setVigenteDesde(desde);
		comercio.setVigenteHasta(datos.vigenteHasta());
		comercio.setBonificado(Boolean.TRUE.equals(datos.bonificado()));
		comercio.setActivo(datos.activo() == null || datos.activo());
		comercio.setNotas(textoONulo(datos.notas()));
	}

	/**
	 * URL de destino. Acepta una URL http(s) con cualquier tipo; con WHATSAPP también un número de teléfono
	 * (→ https://wa.me/<dígitos>) y con INSTAGRAM un usuario (→ https://www.instagram.com/<usuario>/).
	 */
	static String destino(DestinoTipo tipo, String texto) {
		String limpio = texto.strip();
		if (URL.matcher(limpio).matches()) {
			return limpio;
		}
		switch (tipo) {
			case WHATSAPP -> {
				if (TELEFONO.matcher(limpio).matches()) {
					String digitos = limpio.replaceAll("\\D", "");
					if (digitos.length() >= 6 && digitos.length() <= 15) {
						return "https://wa.me/" + digitos;
					}
				}
				throw new DatosInvalidosException("destinoUrl",
						"Poné un número de WhatsApp con código de área (p. ej. 5492296123456) o una URL https://wa.me/…");
			}
			case INSTAGRAM -> {
				try {
					return Instagram.normalizar(limpio)
							.map(usuario -> "https://www.instagram.com/" + usuario + "/")
							.orElseThrow();
				} catch (IllegalArgumentException e) {
					throw new DatosInvalidosException("destinoUrl", "Poné el usuario de Instagram o la URL del perfil");
				}
			}
			default -> throw new DatosInvalidosException("destinoUrl",
					"El destino tiene que ser una URL que empiece con http:// o https://");
		}
	}

	private Set<Categoria> categorias(List<String> slugs) {
		Set<Categoria> resultado = new LinkedHashSet<>();
		if (slugs == null) {
			return resultado;
		}
		Map<String, Categoria> porSlug = categorias.findAll().stream()
				.collect(Collectors.toMap(Categoria::getSlug, Function.identity()));
		for (String slug : slugs) {
			String limpio = slug == null ? "" : slug.strip();
			Categoria categoria = porSlug.get(limpio);
			if (categoria == null) {
				throw new DatosInvalidosException("categorias", "La categoría '%s' no existe".formatted(limpio));
			}
			resultado.add(categoria);
		}
		return resultado;
	}

	/** Solo imágenes servidas por este backend (subidas con POST /admin/media). */
	private String imagenUrl(String campo, String url) {
		String limpia = textoONulo(url);
		if (limpia != null && !media.esUrlPropia(limpia)) {
			throw new DatosInvalidosException(campo, "La imagen tiene que subirse con POST /admin/media");
		}
		return limpia;
	}

	private Comercio buscar(Long id) {
		return comercios.findConCategoriasById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe el comercio " + id));
	}

	private LocalDate hoy() {
		return LocalDate.now(clock);
	}

	private static String textoONulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}
}
