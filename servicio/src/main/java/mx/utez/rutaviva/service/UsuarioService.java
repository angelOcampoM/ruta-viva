package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.LoginRequest;
import mx.utez.rutaviva.dto.RegistroRequest;
import mx.utez.rutaviva.dto.SesionDto;
import mx.utez.rutaviva.dto.UsuarioDto;
import mx.utez.rutaviva.dto.UsuarioRequest;
import mx.utez.rutaviva.model.Rol;
import mx.utez.rutaviva.model.Usuario;
import mx.utez.rutaviva.repository.RutaRepository;
import mx.utez.rutaviva.repository.UsuarioRepository;
import mx.utez.rutaviva.seguridad.IntentosLogin;
import mx.utez.rutaviva.seguridad.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
@Transactional
public class UsuarioService {

    private static final int CONTRASENA_MINIMA = 8;

    private final UsuarioRepository usuarios;
    private final RutaRepository rutas;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final IntentosLogin intentos;
    /** Se compara contra este hash si el correo no existe, para tardar lo mismo en ambos casos. */
    private final String hashFalso;

    public UsuarioService(UsuarioRepository usuarios, RutaRepository rutas, PasswordEncoder encoder,
                          TokenService tokens, IntentosLogin intentos) {
        this.usuarios = usuarios;
        this.rutas = rutas;
        this.encoder = encoder;
        this.tokens = tokens;
        this.intentos = intentos;
        this.hashFalso = encoder.encode("no-existe");
    }

    public SesionDto login(LoginRequest req) {
        String correo = normalizar(req.correo());
        if (intentos.bloqueado(correo)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera 5 minutos y vuelve a probar");
        }
        Usuario u = usuarios.findByCorreo(correo).orElse(null);
        boolean coincide = encoder.matches(req.contrasena(), u == null ? hashFalso : u.getContrasena());
        if (u == null || !coincide || !u.isActivo()) {
            intentos.fallo(correo);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        intentos.exito(correo);
        return new SesionDto(tokens.generar(u), UsuarioDto.de(u));
    }

    public SesionDto registrar(RegistroRequest req) {
        String correo = normalizar(req.correo());
        validarCorreoLibre(correo);
        Usuario u = usuarios.save(new Usuario(req.nombre().trim(), correo, encoder.encode(req.contrasena()), Rol.PASAJERO));
        return new SesionDto(tokens.generar(u), UsuarioDto.de(u));
    }

    @Transactional(readOnly = true)
    public UsuarioDto ver(Long id) {
        return UsuarioDto.de(buscar(id));
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar() {
        return usuarios.findAll().stream().map(UsuarioDto::de).toList();
    }

    public UsuarioDto crear(UsuarioRequest req) {
        String correo = normalizar(req.correo());
        validarCorreoLibre(correo);
        validarContrasena(req.contrasena());
        Usuario u = new Usuario(req.nombre().trim(), correo, encoder.encode(req.contrasena()), req.rol());
        u.setActivo(req.activo());
        u.setRutaId(rutaPara(req));
        return UsuarioDto.de(usuarios.save(u));
    }

    public UsuarioDto editar(Long id, UsuarioRequest req, Long quien) {
        Usuario u = buscar(id);
        if (id.equals(quien) && (req.rol() != Rol.SUPERADMIN || !req.activo())) {
            throw new IllegalArgumentException("No puedes quitarte el rol ni desactivar tu propia cuenta");
        }
        String correo = normalizar(req.correo());
        if (!correo.equals(u.getCorreo())) {
            validarCorreoLibre(correo);
        }
        if (req.contrasena() != null && !req.contrasena().isEmpty()) {
            validarContrasena(req.contrasena());
            u.setContrasena(encoder.encode(req.contrasena()));
        }
        u.setNombre(req.nombre().trim());
        u.setCorreo(correo);
        u.setRol(req.rol());
        u.setActivo(req.activo());
        u.setRutaId(rutaPara(req));
        return UsuarioDto.de(u);
    }

    public void eliminar(Long id, Long quien) {
        if (id.equals(quien)) {
            throw new IllegalArgumentException("No puedes eliminar tu propia cuenta");
        }
        usuarios.delete(buscar(id));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new NoSuchElementException("El usuario no existe"));
    }

    private Long rutaPara(UsuarioRequest req) {
        if (req.rol() != Rol.CHOFER || req.rutaId() == null) {
            return null;
        }
        if (!rutas.existsById(req.rutaId())) {
            throw new NoSuchElementException("La ruta asignada no existe");
        }
        return req.rutaId();
    }

    private void validarCorreoLibre(String correo) {
        if (usuarios.existsByCorreo(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya hay una cuenta con ese correo");
        }
    }

    private static void validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.length() < CONTRASENA_MINIMA) {
            throw new IllegalArgumentException("La contraseña debe tener al menos " + CONTRASENA_MINIMA + " caracteres");
        }
    }

    private static String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }
}
