package com.quehay.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

/** Unitarios de media: detección de tipo, validación y almacenamiento local. */
class MediaTest {

	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0 };
	private static final byte[] JPG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0 };
	private static final byte[] WEBP = "RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.US_ASCII);

	@TempDir
	Path dir;

	@Test
	void detectaElTipoPorContenido() {
		assertThat(TipoImagen.detectar(PNG)).contains(TipoImagen.PNG);
		assertThat(TipoImagen.detectar(JPG)).contains(TipoImagen.JPEG);
		assertThat(TipoImagen.detectar(WEBP)).contains(TipoImagen.WEBP);
		assertThat(TipoImagen.detectar("GIF89a".getBytes(StandardCharsets.US_ASCII))).isEmpty();
		assertThat(TipoImagen.detectar("RIFF\0\0\0\0WAVE".getBytes(StandardCharsets.US_ASCII))).isEmpty();
		assertThat(TipoImagen.detectar(new byte[] { (byte) 0xFF })).isEmpty();
		assertThat(TipoImagen.detectar(new byte[0])).isEmpty();
	}

	@Test
	void validadorRechazaTamanoYTipo() {
		var validador = new ValidadorImagen(props(DataSize.ofBytes(20)));

		assertThat(validador.validar(new MockMultipartFile("imagen", "x.bin", "x/y", PNG)).tipo())
				.isEqualTo(TipoImagen.PNG);
		assertThatThrownBy(() -> validador.validar(new MockMultipartFile("imagen", "x.png", "image/png",
				Arrays.copyOf(PNG, 21))))
				.isInstanceOf(ImagenDemasiadoGrandeException.class);
		assertThatThrownBy(() -> validador.validar(new MockMultipartFile("imagen", "x.jpg", "image/jpeg",
				"hola".getBytes(StandardCharsets.UTF_8))))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessage("La imagen tiene que ser JPG, PNG o WebP");
		assertThatThrownBy(() -> validador.validar(new MockMultipartFile("imagen", new byte[0])))
				.isInstanceOf(ImagenInvalidaException.class);
	}

	@Test
	void guardaConNombreGeneradoYUrlAbsoluta() throws Exception {
		var almacenamiento = new AlmacenamientoLocal(props(DataSize.ofMegabytes(5)));

		var archivo = almacenamiento.guardar("eventos", PNG, TipoImagen.PNG);

		assertThat(archivo.clave()).matches("eventos/[0-9a-f-]{36}\\.png");
		assertThat(archivo.url()).isEqualTo("https://api.example.com/media/" + archivo.clave());
		assertThat(Files.readAllBytes(dir.resolve(archivo.clave()))).isEqualTo(PNG);
		try (var archivos = Files.list(dir.resolve("eventos"))) {
			assertThat(archivos).hasSize(1); // sin temporales colgados
		}

		almacenamiento.borrar(archivo.clave());
		assertThat(dir.resolve(archivo.clave())).doesNotExist();
	}

	@Test
	void noPermiteCarpetasNiRutasFueraDelDirectorio() {
		var almacenamiento = new AlmacenamientoLocal(props(DataSize.ofMegabytes(5)));

		assertThatThrownBy(() -> almacenamiento.guardar("../afuera", PNG, TipoImagen.PNG))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> almacenamiento.guardar("eventos/sub", PNG, TipoImagen.PNG))
				.isInstanceOf(IllegalArgumentException.class);
		// borrar con una clave maliciosa no toca nada fuera del directorio
		almacenamiento.borrar("../../algo-importante.txt");
	}

	@Test
	void urlPublicaTieneQueSerAbsoluta() {
		assertThatThrownBy(() -> new MediaProperties(dir, "/media", null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThat(new MediaProperties(dir, "https://x.com/media/", null).urlPublica())
				.isEqualTo("https://x.com/media");
		assertThat(new MediaProperties(dir, "https://x.com/media", null).tamanoMaximo())
				.isEqualTo(DataSize.ofMegabytes(5));
	}

	private MediaProperties props(DataSize tamano) {
		return new MediaProperties(dir, "https://api.example.com/media/", tamano);
	}
}
