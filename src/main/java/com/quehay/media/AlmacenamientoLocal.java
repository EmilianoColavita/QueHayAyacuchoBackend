package com.quehay.media;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Guarda los archivos en una carpeta local (en producción, un volumen Docker).
 * Los sirve {@link MediaWebConfig} en /media/**.
 *
 * Seguridad: el nombre del archivo es siempre un UUID + la extensión del formato detectado;
 * la carpeta es una constante del sistema. Además se verifica que la ruta final quede dentro
 * del directorio raíz (defensa contra path traversal).
 */
@Service
public class AlmacenamientoLocal implements StorageService {

	private static final Logger log = LoggerFactory.getLogger(AlmacenamientoLocal.class);
	private static final Pattern CARPETA_VALIDA = Pattern.compile("[a-z0-9-]+");

	private final Path raiz;
	private final String urlPublica;

	public AlmacenamientoLocal(MediaProperties props) {
		this.raiz = props.directorio().toAbsolutePath().normalize();
		this.urlPublica = props.urlPublica();
		try {
			Files.createDirectories(raiz);
		} catch (IOException e) {
			throw new UncheckedIOException("No se pudo crear el directorio de media " + raiz, e);
		}
		log.info("Media: archivos en {} servidos en {}", raiz, urlPublica);
	}

	@Override
	public ArchivoGuardado guardar(String carpeta, byte[] contenido, TipoImagen tipo) {
		if (carpeta == null || !CARPETA_VALIDA.matcher(carpeta).matches()) {
			throw new IllegalArgumentException("Carpeta de media inválida: " + carpeta);
		}
		String clave = carpeta + "/" + UUID.randomUUID() + "." + tipo.extension();
		Path destino = resolver(clave);
		try {
			Files.createDirectories(destino.getParent());
			Path temporal = Files.createTempFile(destino.getParent(), ".subida-", ".tmp");
			try {
				Files.write(temporal, contenido);
				Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE);
			} finally {
				Files.deleteIfExists(temporal);
			}
		} catch (IOException e) {
			throw new UncheckedIOException("No se pudo guardar el archivo " + clave, e);
		}
		return new ArchivoGuardado(clave, urlPublica + "/" + clave);
	}

	@Override
	public void borrar(String clave) {
		try {
			Files.deleteIfExists(resolver(clave));
		} catch (IOException | IllegalArgumentException e) {
			log.warn("No se pudo borrar el archivo de media {}", clave, e);
		}
	}

	Path raiz() {
		return raiz;
	}

	private Path resolver(String clave) {
		Path ruta = raiz.resolve(clave).normalize();
		if (!ruta.startsWith(raiz) || ruta.equals(raiz)) {
			throw new IllegalArgumentException("Ruta de media fuera del directorio permitido: " + clave);
		}
		return ruta;
	}
}
