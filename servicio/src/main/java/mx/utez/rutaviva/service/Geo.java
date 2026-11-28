package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.Coordenada;

import java.util.ArrayList;
import java.util.List;

/** Calculos geograficos simples: distancia haversine y avance sobre el trazo. */
public final class Geo {

    private static final double RADIO_TIERRA_M = 6_371_000;

    private Geo() {
    }

    /** Distancia en metros entre dos puntos. */
    public static double distancia(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * RADIO_TIERRA_M * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Indice del punto del trazo mas cercano a (lat, lng). */
    public static int indiceMasCercano(List<Coordenada> trazo, double lat, double lng) {
        int mejor = 0;
        double menor = Double.MAX_VALUE;
        for (int i = 0; i < trazo.size(); i++) {
            Coordenada c = trazo.get(i);
            double d = distancia(lat, lng, c.lat(), c.lng());
            if (d < menor) {
                menor = d;
                mejor = i;
            }
        }
        return mejor;
    }

    /** Metros recorridos sobre el trazo entre dos indices (desde <= hasta). */
    public static double distanciaSobreTrazo(List<Coordenada> trazo, int desde, int hasta) {
        double total = 0;
        for (int i = desde; i < hasta; i++) {
            Coordenada a = trazo.get(i);
            Coordenada b = trazo.get(i + 1);
            total += distancia(a.lat(), a.lng(), b.lat(), b.lng());
        }
        return total;
    }

    /**
     * Agrega puntos intermedios para que haya uno cada "pasoMetros".
     * Sirve para que el trazo sea suave y el ETA mas preciso.
     */
    public static List<Coordenada> densificar(List<Coordenada> vertices, double pasoMetros) {
        List<Coordenada> salida = new ArrayList<>();
        for (int i = 0; i < vertices.size() - 1; i++) {
            Coordenada a = vertices.get(i);
            Coordenada b = vertices.get(i + 1);
            double d = distancia(a.lat(), a.lng(), b.lat(), b.lng());
            int pasos = Math.max(1, (int) Math.ceil(d / pasoMetros));
            for (int p = 0; p < pasos; p++) {
                double t = (double) p / pasos;
                salida.add(new Coordenada(a.lat() + (b.lat() - a.lat()) * t, a.lng() + (b.lng() - a.lng()) * t));
            }
        }
        salida.add(vertices.get(vertices.size() - 1));
        return salida;
    }
}
