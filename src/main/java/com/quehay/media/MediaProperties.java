package com.quehay.media;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Configuración de las imágenes subidas.
 *
 * @param directorio  carpeta donde se guardan los archivos (en Docker, un volumen). Env: MEDIA_DIR
 * @param urlPublica  URL absoluta y pública con la que el navegador pide los archivos, sin barra final
 *                    (p. ej. https://api.quehayayacucho.com.ar/media). Env: MEDIA_PUBLIC_URL
 * @param tamanoMaximo tamaño máximo de una imagen (5 MB)
 */
@ConfigurationProperties(prefix = "app.media")
public record MediaProperties(Path directorio, String urlPublica, DataSize tamanoMaximo) {

	public MediaProperties {
		if (directorio == null) {
			throw new IllegalArgumentException("Falta configurar app.media.directorio (MEDIA_DIR)");
		}
		if (urlPublica == null || urlPublica.isBlank()) {
			throw new IllegalArgumentException("Falta configurar app.media.url-publica (MEDIA_PUBLIC_URL)");
		}
		urlPublica = urlPublica.strip().replaceAll("/+$", "");
		if (!urlPublica.startsWith("http://") && !urlPublica.startsWith("https://")) {
			throw new IllegalArgumentException("app.media.url-publica tiene que ser una URL absoluta (http/https)");
		}
		tamanoMaximo = tamanoMaximo == null ? DataSize.ofMegabytes(5) : tamanoMaximo;
	}

	/** true si la URL es de un archivo servido por este backend (subido con POST /admin/media o una propuesta). */
	public boolean esUrlPropia(String url) {
		return url != null && url.startsWith(urlPublica + "/");
	}
}
