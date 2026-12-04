package mx.utez.rutaviva.repository;

import mx.utez.rutaviva.model.PuntoRuta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PuntoRutaRepository extends JpaRepository<PuntoRuta, Long> {

    List<PuntoRuta> findByRutaIdOrderByOrdenAsc(Long rutaId);

    @Modifying
    @Query("delete from PuntoRuta p where p.rutaId = :rutaId")
    void borrarDeRuta(Long rutaId);
}
