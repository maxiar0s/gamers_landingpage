package cl.gamers.eventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AlmacenFotosTests {

    @TempDir Path directorio;

    @Test void guardaPngConNombreUuidYDevuelveUrlMedia() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        byte[] contenido = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        String url = almacen.guardar(new MockMultipartFile("foto", "pixel.png", "image/png", contenido));

        assertTrue(url.matches("/media/[0-9a-f-]{36}\\.png"), url);
        Path guardado = directorio.resolve(url.substring("/media/".length()));
        assertArrayEquals(contenido, Files.readAllBytes(guardado));
    }

    @Test void aceptaJpegYWebpConExtensionCorrecta() {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());

        String jpg = almacen.guardar(new MockMultipartFile("foto", "foto.jpg", "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0}));
        String webp = almacen.guardar(new MockMultipartFile("foto", "foto.webp", "image/webp",
                new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}));

        assertTrue(jpg.startsWith("/media/") && jpg.endsWith(".jpg"), jpg);
        assertTrue(webp.startsWith("/media/") && webp.endsWith(".webp"), webp);
        assertNotEquals(jpg, webp, "Cada archivo recibe un nombre UUID distinto");
    }

    @Test void rechazaTipoNoPermitidoSinEscribirArchivos() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        MultipartFile gif = new MockMultipartFile("foto", "animado.gif", "image/gif", new byte[]{1, 2});

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> almacen.guardar(gif));

        assertEquals("Formato no permitido: usa PNG, JPG o WebP", error.getMessage());
        try (Stream<Path> archivos = Files.list(directorio)) {
            assertEquals(0, archivos.count());
        }
    }

    @Test void rechazaTamanioMayorA5MbSinEscribirArchivos() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        byte[] grande = new byte[(int) AlmacenFotos.MAX_BYTES + 1];
        MultipartFile archivo = new MockMultipartFile("foto", "grande.png", "image/png", grande);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> almacen.guardar(archivo));

        assertEquals("La fotografía no puede superar los 5 MB", error.getMessage());
        try (Stream<Path> archivos = Files.list(directorio)) {
            assertEquals(0, archivos.count());
        }
    }

    @Test void rechazaPathTraversalEnElNombreOriginal() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        MultipartFile traversal = new MockMultipartFile("foto", "../oculta.png", "image/png", new byte[]{1});

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> almacen.guardar(traversal));

        assertEquals("Nombre de archivo no permitido", error.getMessage());
        try (Stream<Path> archivos = Files.list(directorio)) {
            assertEquals(0, archivos.count());
        }
    }

    @Test void rechazaContenidoQueNoEsLaImagenDeclarada() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        MultipartFile falsa = new MockMultipartFile("foto", "falsa.png", "image/png",
                "<html><script>alert(1)</script></html>".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> almacen.guardar(falsa));

        assertEquals("El archivo no es una imagen PNG, JPG o WebP válida", error.getMessage());
        try (Stream<Path> archivos = Files.list(directorio)) {
            assertEquals(0, archivos.count());
        }
    }

    @Test void rechazaPngConSoloLosPrimerosCuatroBytesDeFirma() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        byte[] firmaIncompleta = {(byte) 0x89, 0x50, 0x4E, 0x47, 0, 0, 0, 0};
        MultipartFile archivo = new MockMultipartFile(
                "foto", "falsa.png", "image/png", firmaIncompleta);

        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> almacen.guardar(archivo));

        assertEquals("El archivo no es una imagen PNG, JPG o WebP válida", error.getMessage());
        try (Stream<Path> archivos = Files.list(directorio)) {
            assertEquals(0, archivos.count());
        }
    }

    @Test void rechazaArchivoVacio() {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        MultipartFile vacio = new MockMultipartFile("foto", "vacio.png", "image/png", new byte[0]);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> almacen.guardar(vacio));

        assertEquals("La fotografía está vacía", error.getMessage());
    }

    @Test void rechazaTipoNulo() {
        AlmacenFotos almacen = new AlmacenFotos(directorio.toString());
        MultipartFile sinTipo = new MockMultipartFile("foto", "foto.png", null, new byte[]{1});

        assertThrows(IllegalArgumentException.class, () -> almacen.guardar(sinTipo));
    }
}
