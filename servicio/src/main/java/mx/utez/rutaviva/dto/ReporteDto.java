package mx.utez.rutaviva.dto;

import mx.utez.rutaviva.model.TipoReporte;

/** creadoEn va como instante ISO en UTC (2026-11-28T16:15:00Z) para que REST y WebSocket den lo mismo. */
public record ReporteDto(Long id, Long rutaId, TipoReporte tipo, double lat, double lng, String creadoEn) {
}
