package mx.utez.rutaviva.dto;

import jakarta.validation.constraints.NotNull;
import mx.utez.rutaviva.model.TipoReporte;

public record ReporteRequest(@NotNull Long rutaId, @NotNull TipoReporte tipo,
                             @NotNull Double lat, @NotNull Double lng) {
}
