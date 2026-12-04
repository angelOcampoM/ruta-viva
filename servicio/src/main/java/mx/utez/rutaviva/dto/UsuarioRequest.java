package mx.utez.rutaviva.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.utez.rutaviva.model.Rol;

/** Alta y edicion desde el panel. Al editar, la contrasena vacia significa "no cambiarla". */
public record UsuarioRequest(
        @NotBlank(message = "es obligatorio") @Size(max = 80) String nombre,
        @NotBlank(message = "es obligatorio") @Email(message = "no es valido") @Size(max = 120) String correo,
        @Size(max = 72) String contrasena,
        @NotNull(message = "es obligatorio") Rol rol,
        boolean activo,
        Long rutaId) {
}
