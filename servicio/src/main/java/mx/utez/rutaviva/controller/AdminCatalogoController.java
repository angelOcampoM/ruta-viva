package mx.utez.rutaviva.controller;

import jakarta.validation.Valid;
import mx.utez.rutaviva.dto.*;
import mx.utez.rutaviva.service.CatalogoService;
import mx.utez.rutaviva.service.ReporteService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Catalogos del SuperAdmin: rutas, paradas y revision de reportes. */
@RestController
@RequestMapping("/admin")
public class AdminCatalogoController {

    private final CatalogoService catalogo;
    private final ReporteService reportes;

    public AdminCatalogoController(CatalogoService catalogo, ReporteService reportes) {
        this.catalogo = catalogo;
        this.reportes = reportes;
    }

    @PostMapping("/rutas")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RutaResumen> crearRuta(@Valid @RequestBody RutaRequest req) {
        return ApiResponse.created(catalogo.crearRuta(req));
    }

    @PutMapping("/rutas/{id}")
    public ApiResponse<RutaResumen> editarRuta(@PathVariable Long id, @Valid @RequestBody RutaRequest req) {
        return ApiResponse.ok(catalogo.editarRuta(id, req));
    }

    @DeleteMapping("/rutas/{id}")
    public ApiResponse<Void> eliminarRuta(@PathVariable Long id) {
        catalogo.eliminarRuta(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/paradas")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ParadaDto> crearParada(@Valid @RequestBody ParadaRequest req) {
        return ApiResponse.created(catalogo.crearParada(req));
    }

    @PutMapping("/paradas/{id}")
    public ApiResponse<ParadaDto> editarParada(@PathVariable Long id, @Valid @RequestBody ParadaRequest req) {
        return ApiResponse.ok(catalogo.editarParada(id, req));
    }

    @DeleteMapping("/paradas/{id}")
    public ApiResponse<Void> eliminarParada(@PathVariable Long id) {
        catalogo.eliminarParada(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/reportes")
    public ApiResponse<List<ReporteDto>> reportes() {
        return ApiResponse.ok(reportes.ultimos());
    }

    @DeleteMapping("/reportes/{id}")
    public ApiResponse<Void> eliminarReporte(@PathVariable Long id) {
        reportes.eliminar(id);
        return ApiResponse.ok(null);
    }
}
