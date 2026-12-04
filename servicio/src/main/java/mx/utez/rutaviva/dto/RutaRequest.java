package mx.utez.rutaviva.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** trazo: vertices dibujados en el mapa. Al editar, null significa "conservar el trazo actual". */
public record RutaRequest(
        @NotBlank(message = "es obligatorio") @Size(max = 80) String nombre,
        @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "debe ser hexadecimal, ej. #e4572e") String color,
        @NotNull(message = "es obligatoria") @DecimalMin(value = "0", message = "no puede ser negativa")
        @DecimalMax(value = "999", message = "es demasiado alta") BigDecimal tarifa,
        @Size(min = 2, max = 500, message = "debe tener al menos 2 puntos") List<@NotNull Coordenada> trazo) {
}
