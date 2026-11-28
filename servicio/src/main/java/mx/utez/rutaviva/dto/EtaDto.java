package mx.utez.rutaviva.dto;

/**
 * Tiempo estimado a una parada. Si no hay unidades que vengan hacia la parada,
 * minutos y unidadId vienen en null.
 */
public record EtaDto(Long paradaId, String parada, Integer minutos, String unidadId, Double distanciaMetros) {
}
