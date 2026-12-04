package mx.utez.rutaviva.repository;

import mx.utez.rutaviva.model.Reporte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    List<Reporte> findByRutaIdAndCreadoEnAfterOrderByCreadoEnDesc(Long rutaId, LocalDateTime desde);

    List<Reporte> findTop100ByOrderByCreadoEnDesc();

    @Modifying
    @Query("delete from Reporte r where r.rutaId = :rutaId")
    void borrarDeRuta(Long rutaId);
}
