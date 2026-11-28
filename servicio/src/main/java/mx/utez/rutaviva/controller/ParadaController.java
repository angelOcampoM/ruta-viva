package mx.utez.rutaviva.controller;

import mx.utez.rutaviva.dto.ApiResponse;
import mx.utez.rutaviva.dto.EtaDto;
import mx.utez.rutaviva.service.EtaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/paradas")
public class ParadaController {

    private final EtaService etaService;

    public ParadaController(EtaService etaService) {
        this.etaService = etaService;
    }

    @GetMapping("/{id}/eta")
    public ApiResponse<EtaDto> eta(@PathVariable Long id) {
        return ApiResponse.ok(etaService.calcular(id));
    }
}
