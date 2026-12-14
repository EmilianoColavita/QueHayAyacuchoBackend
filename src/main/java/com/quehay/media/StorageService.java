package com.quehay.media;

/**
 * Almacenamiento de archivos públicos (imágenes de eventos, lugares y noticias).
 * Implementación actual: disco local / volumen Docker ({@link AlmacenamientoLocal}).
 * Más adelante se puede cambiar por S3 o Cloudflare R2 sin tocar a quien lo usa.
 */
public interface StorageService {

	/**
	 * Guarda el archivo con un nombre generado (nunca el que manda el usuario).
	 *
	 * @param carpeta   carpeta lógica fija del sistema (p. ej. "eventos"), no viene del usuario
	 * @param contenido bytes del archivo
	 * @param tipo      formato ya validado
	 * @return el archivo guardado, con su clave interna y su URL pública absoluta
	 */
	ArchivoGuardado guardar(String carpeta, byte[] contenido, TipoImagen tipo);

	/** Borra un archivo guardado. No falla si no existe. */
	void borrar(String clave);

	/**
	 * @param clave ruta relativa dentro del almacenamiento (p. ej. "eventos/3f2a….jpg")
	 * @param url   URL absoluta y pública para el navegador
	 */
	record ArchivoGuardado(String clave, String url) {
	}
}
