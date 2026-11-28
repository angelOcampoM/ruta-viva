package mx.utez.rutaviva.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Lo que manda el celular del pasajero cada 5 s. unidadId es un UUID anonimo. */
public record PosicionRequest(
        @NotBlank @Size(max = 64) String unidadId,
        @NotNull Long rutaId,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng) {
}
