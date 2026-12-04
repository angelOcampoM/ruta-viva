package mx.utez.rutaviva.dto;

/** Una unidad activa. velocidad en km/h, ts en milisegundos, tipo = CHOFER, PASAJERO o SIMULADA. */
public record UnidadDto(String unidadId, Long rutaId, double lat, double lng, double velocidad, long ts, String tipo) {
}
