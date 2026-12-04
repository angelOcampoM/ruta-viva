package mx.utez.rutaviva.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Registro publico: siempre crea un PASAJERO, por eso no recibe rol. */
public record RegistroRequest(
        @NotBlank(message = "es obligatorio") @Size(max = 80) String nombre,
        @NotBlank(message = "es obligatorio") @Email(message = "no es valido") @Size(max = 120) String correo,
        @NotBlank(message = "es obligatoria") @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres") String contrasena) {
}
