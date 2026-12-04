package mx.utez.rutaviva.dto;

import mx.utez.rutaviva.model.Rol;
import mx.utez.rutaviva.model.Usuario;

/** Lo que ve el front de un usuario: nunca incluye la contrasena. */
public record UsuarioDto(Long id, String nombre, String correo, Rol rol, boolean activo, Long rutaId) {

    public static UsuarioDto de(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(), u.isActivo(), u.getRutaId());
    }
}
