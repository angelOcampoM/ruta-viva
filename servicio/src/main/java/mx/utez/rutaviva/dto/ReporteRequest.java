package mx.utez.rutaviva.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import mx.utez.rutaviva.model.TipoReporte;

public record ReporteRequest(@NotNull Long rutaId, @NotNull TipoReporte tipo,
                             @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
                             @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng) {
}
