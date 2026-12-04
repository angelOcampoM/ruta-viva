package mx.utez.rutaviva.seguridad;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Despues de 5 contrasenas incorrectas, ese correo espera 5 minutos. */
@Component
public class IntentosLogin {

    static final int MAXIMO = 5;
    static final Duration ESPERA = Duration.ofMinutes(5);

    private record Registro(int fallos, Instant ultimo) {
    }

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    public boolean bloqueado(String correo) {
        Registro r = registros.get(correo);
        return r != null && r.fallos() >= MAXIMO && vigente(r);
    }

    public void fallo(String correo) {
        registros.values().removeIf(r -> !vigente(r));
        registros.merge(correo, new Registro(1, Instant.now()),
                (previo, nuevo) -> new Registro(previo.fallos() + 1, nuevo.ultimo()));
    }

    public void exito(String correo) {
        registros.remove(correo);
    }

    private static boolean vigente(Registro r) {
        return r.ultimo().plus(ESPERA).isAfter(Instant.now());
    }
}
