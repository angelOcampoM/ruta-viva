package mx.utez.rutaviva.controller;

import jakarta.validation.Valid;
import mx.utez.rutaviva.dto.ApiResponse;
import mx.utez.rutaviva.dto.ReporteDto;
import mx.utez.rutaviva.dto.ReporteRequest;
import mx.utez.rutaviva.service.ReporteService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReporteDto> crear(@Valid @RequestBody ReporteRequest req) {
        return ApiResponse.created(reporteService.crear(req));
    }
}
