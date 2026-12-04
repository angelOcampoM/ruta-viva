package mx.utez.rutaviva.config;

import mx.utez.rutaviva.model.Rol;
import mx.utez.rutaviva.model.Usuario;
import mx.utez.rutaviva.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Crea el primer SuperAdmin con los datos del .env si todavia no hay ninguno. */
@Component
public class AdminLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminLoader.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String correo;
    private final String contrasena;

    public AdminLoader(UsuarioRepository usuarios, PasswordEncoder encoder,
                       @Value("${rutaviva.admin.correo}") String correo,
                       @Value("${rutaviva.admin.contrasena}") String contrasena) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.correo = correo.trim().toLowerCase(Locale.ROOT);
        this.contrasena = contrasena;
    }

    @Override
    public void run(String... args) {
        if (usuarios.existsByRol(Rol.SUPERADMIN)) {
            return;
        }
        if (contrasena.length() < 8) {
            throw new IllegalStateException("ENV_ADMIN_PASS debe tener al menos 8 caracteres");
        }
        usuarios.save(new Usuario("Administrador", correo, encoder.encode(contrasena), Rol.SUPERADMIN));
        log.info("SuperAdmin inicial creado");
    }
}
