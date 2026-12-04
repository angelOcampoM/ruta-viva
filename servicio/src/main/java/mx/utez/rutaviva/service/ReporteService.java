package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.ReporteDto;
import mx.utez.rutaviva.dto.ReporteRequest;
import mx.utez.rutaviva.model.Reporte;
import mx.utez.rutaviva.repository.ReporteRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ReporteService {

    /** Solo mostramos los reportes de los ultimos 30 minutos. */
    private static final int MINUTOS_VIGENCIA = 30;

    private final ReporteRepository reportes;
    private final RutaService rutaService;
    private final SimpMessagingTemplate ws;

    public ReporteService(ReporteRepository reportes, RutaService rutaService, SimpMessagingTemplate ws) {
        this.reportes = reportes;
        this.rutaService = rutaService;
        this.ws = ws;
    }

    @Transactional
    public ReporteDto crear(ReporteRequest req) {
        if (!rutaService.existe(req.rutaId())) {
            throw new NoSuchElementException("La ruta " + req.rutaId() + " no existe");
        }
        Reporte r = new Reporte();
        r.setRutaId(req.rutaId());
        r.setTipo(req.tipo());
        r.setLat(req.lat());
        r.setLng(req.lng());
        ReporteDto dto = aDto(reportes.save(r));
        ws.convertAndSend("/topic/ruta/" + req.rutaId() + "/reportes", dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<ReporteDto> recientes(Long rutaId) {
        LocalDateTime desde = LocalDateTime.now().minusMinutes(MINUTOS_VIGENCIA);
        return reportes.findByRutaIdAndCreadoEnAfterOrderByCreadoEnDesc(rutaId, desde).stream()
                .map(ReporteService::aDto)
                .toList();
    }

    /** Para el panel del SuperAdmin: los ultimos 100, vigentes o no. */
    @Transactional(readOnly = true)
    public List<ReporteDto> ultimos() {
        return reportes.findTop100ByOrderByCreadoEnDesc().stream().map(ReporteService::aDto).toList();
    }

    @Transactional
    public void eliminar(Long id) {
        reportes.delete(reportes.findById(id)
                .orElseThrow(() -> new NoSuchElementException("El reporte " + id + " no existe")));
    }

    private static ReporteDto aDto(Reporte r) {
        return new ReporteDto(r.getId(), r.getRutaId(), r.getTipo(), r.getLat(), r.getLng(),
                r.getCreadoEn().atZone(ZoneId.systemDefault()).toInstant().toString());
    }
}
