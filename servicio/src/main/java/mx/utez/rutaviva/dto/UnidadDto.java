package mx.utez.rutaviva.dto;

/** Una unidad activa. velocidad en km/h, ts en milisegundos. */
public record UnidadDto(String unidadId, Long rutaId, double lat, double lng, double velocidad, long ts) {
}
