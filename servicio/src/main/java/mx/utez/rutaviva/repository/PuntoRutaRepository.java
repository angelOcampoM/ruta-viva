package mx.utez.rutaviva.repository;

import mx.utez.rutaviva.model.PuntoRuta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PuntoRutaRepository extends JpaRepository<PuntoRuta, Long> {

    List<PuntoRuta> findByRutaIdOrderByOrdenAsc(Long rutaId);
}
