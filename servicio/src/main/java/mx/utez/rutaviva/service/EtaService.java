package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.Coordenada;
import mx.utez.rutaviva.dto.EtaDto;
import mx.utez.rutaviva.dto.UnidadDto;
import mx.utez.rutaviva.model.Parada;
import mx.utez.rutaviva.repository.ParadaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * ETA = distancia sobre el trazo desde la unidad hasta la parada / velocidad.
 * Velocidad minima de 15 km/h para no dar tiempos absurdos cuando la unidad esta en un alto.
 */
@Service
public class EtaService {

    private static final double VELOCIDAD_MINIMA_KMH = 15;
    /** Si la unidad esta a mas de esto del trazo, no la tomamos en cuenta. */
    private static final double MAXIMO_FUERA_DE_RUTA_M = 500;

    private final ParadaRepository paradas;
    private final RutaService rutaService;
    private final PosicionService posiciones;

    public EtaService(ParadaRepository paradas, RutaService rutaService, PosicionService posiciones) {
        this.paradas = paradas;
        this.rutaService = rutaService;
        this.posiciones = posiciones;
    }

    public EtaDto calcular(Long paradaId) {
        Parada parada = paradas.findById(paradaId)
                .orElseThrow(() -> new NoSuchElementException("La parada " + paradaId + " no existe"));
        List<Coordenada> trazo = rutaService.trazo(parada.getRutaId());
        if (trazo.size() < 2) {
            return new EtaDto(parada.getId(), parada.getNombre(), null, null, null);
        }
        int idxParada = Geo.indiceMasCercano(trazo, parada.getLat(), parada.getLng());

        Double mejorMinutos = null;
        String mejorUnidad = null;
        Double mejorDistancia = null;

        for (UnidadDto u : posiciones.activas(parada.getRutaId())) {
            int idxUnidad = Geo.indiceMasCercano(trazo, u.lat(), u.lng());
            Coordenada cercano = trazo.get(idxUnidad);
            if (Geo.distancia(u.lat(), u.lng(), cercano.lat(), cercano.lng()) > MAXIMO_FUERA_DE_RUTA_M) {
                continue;
            }
            if (idxUnidad > idxParada) {
                continue; // ya paso la parada
            }
            double metros = Geo.distanciaSobreTrazo(trazo, idxUnidad, idxParada);
            double kmh = Math.max(u.velocidad(), VELOCIDAD_MINIMA_KMH);
            double minutos = metros / (kmh / 3.6) / 60;
            if (mejorMinutos == null || minutos < mejorMinutos) {
                mejorMinutos = minutos;
                mejorUnidad = u.unidadId();
                mejorDistancia = metros;
            }
        }

        Integer minutos = mejorMinutos == null ? null : (int) Math.ceil(mejorMinutos);
        Double distancia = mejorDistancia == null ? null : (double) Math.round(mejorDistancia);
        return new EtaDto(parada.getId(), parada.getNombre(), minutos, mejorUnidad, distancia);
    }
}
