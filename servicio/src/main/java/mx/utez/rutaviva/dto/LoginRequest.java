package mx.utez.rutaviva.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "es obligatorio") @Size(max = 120) String correo,
        @NotBlank(message = "es obligatoria") @Size(max = 72) String contrasena) {
}
