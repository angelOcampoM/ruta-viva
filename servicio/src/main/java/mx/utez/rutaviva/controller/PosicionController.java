package mx.utez.rutaviva.controller;

import jakarta.validation.Valid;
import mx.utez.rutaviva.dto.ApiResponse;
import mx.utez.rutaviva.dto.PosicionRequest;
import mx.utez.rutaviva.dto.UnidadDto;
import mx.utez.rutaviva.service.PosicionService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posiciones")
public class PosicionController {

    private final PosicionService posicionService;

    public PosicionController(PosicionService posicionService) {
        this.posicionService = posicionService;
    }

    @PostMapping
    public ApiResponse<UnidadDto> registrar(@Valid @RequestBody PosicionRequest req) {
        return ApiResponse.ok(posicionService.registrar(req));
    }

    @DeleteMapping("/{unidadId}")
    public ApiResponse<Void> salir(@PathVariable String unidadId) {
        posicionService.salir(unidadId);
        return ApiResponse.ok(null);
    }
}
