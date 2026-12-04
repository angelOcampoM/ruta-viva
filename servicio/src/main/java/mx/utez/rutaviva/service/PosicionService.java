package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.PosicionRequest;
import mx.utez.rutaviva.dto.UnidadDto;
import mx.utez.rutaviva.model.Usuario;
import mx.utez.rutaviva.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Posiciones en vivo en Redis:
 *   unidad:{id}              hash con rutaId, lat, lng, vel (km/h), ts, tipo, dueno   (expira en 30 s)
 *   ruta:{rutaId}:unidades   set con los ids activos de esa ruta         (expira en 30 s)
 */
@Service
public class PosicionService {

    private static final double VELOCIDAD_MAXIMA_KMH = 120;

    private final StringRedisTemplate redis;
    private final SimpMessagingTemplate ws;
    private final RutaService rutaService;
    private final UsuarioRepository usuarios;
    private final Duration ttl;
    private final boolean simulador;

    public PosicionService(StringRedisTemplate redis, SimpMessagingTemplate ws, RutaService rutaService,
                           UsuarioRepository usuarios,
                           @Value("${rutaviva.posicion.ttl:30}") long ttlSegundos,
                           @Value("${rutaviva.datos-ejemplo:false}") boolean simulador) {
        this.redis = redis;
        this.ws = ws;
        this.rutaService = rutaService;
        this.usuarios = usuarios;
        this.simulador = simulador;
        this.ttl = Duration.ofSeconds(ttlSegundos);
    }

    public UnidadDto registrar(PosicionRequest req, Long usuarioId) {
        if (!rutaService.existe(req.rutaId())) {
            throw new NoSuchElementException("La ruta " + req.rutaId() + " no existe");
        }
        String tipo = tipoPermitido(usuarioId, req.rutaId());
        String clave = claveUnidad(req.unidadId());
        long ahora = System.currentTimeMillis();
        double velocidad = 0;

        Map<Object, Object> previo = redis.opsForHash().entries(clave);
        if (!previo.isEmpty()) {
            validarDueno(previo.get("dueno"), usuarioId);
            String rutaPrevia = (String) previo.get("rutaId");
            if (!req.rutaId().toString().equals(rutaPrevia)) {
                // Cambio de ruta: lo sacamos del set de la ruta anterior
                redis.opsForSet().remove(claveRuta(Long.valueOf(rutaPrevia)), req.unidadId());
            } else {
                velocidad = calcularVelocidad(previo, req.lat(), req.lng(), ahora);
            }
        }

        Map<String, String> datos = new HashMap<>();
        datos.put("rutaId", req.rutaId().toString());
        datos.put("lat", req.lat().toString());
        datos.put("lng", req.lng().toString());
        datos.put("vel", Double.toString(velocidad));
        datos.put("ts", Long.toString(ahora));
        datos.put("tipo", tipo);
        datos.put("dueno", usuarioId.toString());
        redis.opsForHash().putAll(clave, datos);
        redis.expire(clave, ttl);

        String claveRuta = claveRuta(req.rutaId());
        redis.opsForSet().add(claveRuta, req.unidadId());
        redis.expire(claveRuta, ttl);

        UnidadDto unidad = new UnidadDto(req.unidadId(), req.rutaId(), req.lat(), req.lng(), velocidad, ahora, tipo);
        ws.convertAndSend("/topic/ruta/" + req.rutaId(), unidad);
        return unidad;
    }

    /** El pasajero se bajo o dejo de compartir. */
    public void salir(String unidadId, Long usuarioId) {
        String clave = claveUnidad(unidadId);
        Object dueno = redis.opsForHash().get(clave, "dueno");
        if (dueno == null) {
            return; // ya habia expirado
        }
        validarDueno(dueno, usuarioId);
        Object rutaId = redis.opsForHash().get(clave, "rutaId");
        if (rutaId != null) {
            redis.opsForSet().remove(claveRuta(Long.valueOf(rutaId.toString())), unidadId);
        }
        redis.delete(clave);
    }

    public List<UnidadDto> activas(Long rutaId) {
        String claveRuta = claveRuta(rutaId);
        Set<String> ids = redis.opsForSet().members(claveRuta);
        List<UnidadDto> resultado = new ArrayList<>();
        if (ids == null) {
            return resultado;
        }
        for (String id : ids) {
            Map<Object, Object> h = redis.opsForHash().entries(claveUnidad(id));
            if (h.isEmpty() || !rutaId.toString().equals(h.get("rutaId"))) {
                // Ya expiro o se cambio de ruta: limpiamos el set
                redis.opsForSet().remove(claveRuta, id);
                continue;
            }
            resultado.add(new UnidadDto(id, rutaId,
                    Double.parseDouble((String) h.get("lat")),
                    Double.parseDouble((String) h.get("lng")),
                    Double.parseDouble((String) h.get("vel")),
                    Long.parseLong((String) h.get("ts")),
                    (String) h.get("tipo")));
        }
        return resultado;
    }

    /** El chofer solo reporta en su ruta asignada; el SuperAdmin solo simula, y solo en el ambiente de pruebas. */
    private String tipoPermitido(Long usuarioId, Long rutaId) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> new NoSuchElementException("El usuario no existe"));
        return switch (u.getRol()) {
            case PASAJERO -> "PASAJERO";
            case CHOFER -> {
                if (!rutaId.equals(u.getRutaId())) {
                    throw new AccessDeniedException("Esa no es tu ruta asignada");
                }
                yield "CHOFER";
            }
            case SUPERADMIN -> {
                if (!simulador) {
                    throw new AccessDeniedException("El simulador solo funciona en pruebas");
                }
                yield "SIMULADA";
            }
        };
    }

    private static void validarDueno(Object dueno, Long usuarioId) {
        if (!usuarioId.toString().equals(dueno)) {
            throw new AccessDeniedException("Esa unidad es de otro usuario");
        }
    }

    /** Velocidad suavizada (km/h) con la posicion anterior; descarta saltos imposibles del GPS. */
    private double calcularVelocidad(Map<Object, Object> previo, double lat, double lng, long ahora) {
        double velPrevia = Double.parseDouble((String) previo.get("vel"));
        double lat0 = Double.parseDouble((String) previo.get("lat"));
        double lng0 = Double.parseDouble((String) previo.get("lng"));
        long ts0 = Long.parseLong((String) previo.get("ts"));
        double segundos = (ahora - ts0) / 1000.0;
        if (segundos < 1) {
            return velPrevia;
        }
        double instantanea = Geo.distancia(lat0, lng0, lat, lng) / segundos * 3.6;
        if (instantanea > VELOCIDAD_MAXIMA_KMH) {
            return velPrevia;
        }
        return velPrevia == 0 ? instantanea : 0.6 * velPrevia + 0.4 * instantanea;
    }

    private static String claveUnidad(String unidadId) {
        return "unidad:" + unidadId;
    }

    private static String claveRuta(Long rutaId) {
        return "ruta:" + rutaId + ":unidades";
    }
}
