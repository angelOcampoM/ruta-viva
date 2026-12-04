package mx.utez.rutaviva.seguridad;

import mx.utez.rutaviva.model.Usuario;
import mx.utez.rutaviva.repository.UsuarioRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * El rol se lee de la base en cada peticion, no del token: si el SuperAdmin desactiva
 * a alguien o le cambia el rol, aplica de inmediato aunque su token siga vigente.
 */
@Component
public class UsuarioJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarios;

    public UsuarioJwtConverter(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Usuario u = usuarios.findById(Long.valueOf(jwt.getSubject()))
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new InvalidBearerTokenException("La cuenta no existe o esta desactivada"));
        return new JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol().name())), u.getId().toString());
    }
}
