package mx.utez.rutaviva.controller;

import mx.utez.rutaviva.dto.ApiResponse;
import mx.utez.rutaviva.dto.ReporteDto;
import mx.utez.rutaviva.dto.RutaDetalle;
import mx.utez.rutaviva.dto.RutaResumen;
import mx.utez.rutaviva.dto.UnidadDto;
import mx.utez.rutaviva.service.PosicionService;
import mx.utez.rutaviva.service.ReporteService;
import mx.utez.rutaviva.service.RutaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rutas")
public class RutaController {

    private final RutaService rutaService;
    private final PosicionService posicionService;
    private final ReporteService reporteService;

    public RutaController(RutaService rutaService, PosicionService posicionService, ReporteService reporteService) {
        this.rutaService = rutaService;
        this.posicionService = posicionService;
        this.reporteService = reporteService;
    }

    @GetMapping
    public ApiResponse<List<RutaResumen>> listar() {
        return ApiResponse.ok(rutaService.listar());
    }

    @GetMapping("/{id}")
    public ApiResponse<RutaDetalle> detalle(@PathVariable Long id) {
        return ApiResponse.ok(rutaService.detalle(id));
    }

    @GetMapping("/{id}/unidades")
    public ApiResponse<List<UnidadDto>> unidades(@PathVariable Long id) {
        rutaService.buscar(id);
        return ApiResponse.ok(posicionService.activas(id));
    }

    @GetMapping("/{id}/reportes")
    public ApiResponse<List<ReporteDto>> reportes(@PathVariable Long id) {
        rutaService.buscar(id);
        return ApiResponse.ok(reporteService.recientes(id));
    }
}
