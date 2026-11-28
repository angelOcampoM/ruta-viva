package mx.utez.rutaviva.repository;

import mx.utez.rutaviva.model.Reporte;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    List<Reporte> findByRutaIdAndCreadoEnAfterOrderByCreadoEnDesc(Long rutaId, LocalDateTime desde);
}
