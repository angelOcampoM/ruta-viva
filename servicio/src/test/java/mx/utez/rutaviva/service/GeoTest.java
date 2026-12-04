package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.Coordenada;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeoTest {

    private static final Coordenada A = new Coordenada(18.9210, -99.2340);
    private static final Coordenada B = new Coordenada(18.9310, -99.2340);

    @Test
    void unaCentesimaDeLatitudSonUnos1112Metros() {
        assertEquals(1112, Geo.distancia(A.lat(), A.lng(), B.lat(), B.lng()), 1);
    }

    @Test
    void densificarConservaExtremosYRespetaElPaso() {
        List<Coordenada> trazo = Geo.densificar(List.of(A, B), 80);
        assertEquals(A, trazo.getFirst());
        assertEquals(B, trazo.getLast());
        for (int i = 1; i < trazo.size(); i++) {
            assertTrue(Geo.distanciaSobreTrazo(trazo, i - 1, i) <= 80.01);
        }
    }

    @Test
    void encuentraElPuntoMasCercano() {
        assertEquals(1, Geo.indiceMasCercano(List.of(A, B), 18.9300, -99.2341));
    }
}
