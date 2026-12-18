package cl.gamers.eventos;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PerfilFormTests {

    @Test void textoNuloDevuelveConjuntoVacio() {
        assertTrue(PerfilForm.separarJuegos(null).isEmpty());
    }

    @Test void separaPorComaRecortaEspaciosYQuitaVaciosYRepetidos() {
        assertEquals(Set.of("Valorant", "Retro"),
                PerfilForm.separarJuegos(" Valorant, Retro, Valorant, , "));
    }

    @Test void conservaElOrdenDeEntrada() {
        assertEquals(java.util.List.of("Minecraft", "Valorant"),
                PerfilForm.separarJuegos("Minecraft, Valorant").stream().toList());
    }

    @Test void acotaJuegosDemasiadoLargosYCantidadMaxima() {
        String largo = "j".repeat(100);
        assertEquals(80, PerfilForm.separarJuegos(largo).iterator().next().length());
        String veinteYMas = String.join(", ", java.util.stream.IntStream.range(0, 25)
                .mapToObj(i -> "juego" + i).toList());
        assertEquals(PerfilForm.MAX_JUEGOS, PerfilForm.separarJuegos(veinteYMas).size());
    }
}
