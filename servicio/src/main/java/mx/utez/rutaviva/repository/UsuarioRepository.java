package mx.utez.rutaviva.repository;

import mx.utez.rutaviva.model.Rol;
import mx.utez.rutaviva.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    boolean existsByRol(Rol rol);

    List<Usuario> findByRutaId(Long rutaId);
}
