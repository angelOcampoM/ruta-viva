package mx.utez.rutaviva.controller;

import mx.utez.rutaviva.dto.ApiResponse;
import mx.utez.rutaviva.repository.RutaRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Jenkins llama a /api/health al final del pipeline.
 * Responde 200 solo si MySQL y Redis contestan; si no, 503.
 */
@RestController
public class HealthController {

    private final RutaRepository rutas;
    private final StringRedisTemplate redis;

    public HealthController(RutaRepository rutas, StringRedisTemplate redis) {
        this.rutas = rutas;
        this.redis = redis;
    }

    @GetMapping("/api/health")
    public ResponseEntity<ApiResponse<Map<String, String>>> health() {
        Map<String, String> estado = new LinkedHashMap<>();
        boolean ok = true;
        try {
            estado.put("mysql", "UP (" + rutas.count() + " rutas)");
        } catch (Exception e) {
            estado.put("mysql", "DOWN");
            ok = false;
        }
        try {
            redis.opsForValue().set("health", "ok");
            estado.put("redis", "UP");
        } catch (Exception e) {
            estado.put("redis", "DOWN");
            ok = false;
        }
        int status = ok ? 200 : 503;
        return ResponseEntity.status(status)
                .body(new ApiResponse<>(estado, ok ? "OK" : "Servicio degradado", status));
    }
}
