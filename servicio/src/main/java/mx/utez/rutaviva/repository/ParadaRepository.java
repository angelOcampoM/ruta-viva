package mx.utez.rutaviva.repository;

import mx.utez.rutaviva.model.Parada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParadaRepository extends JpaRepository<Parada, Long> {

    List<Parada> findByRutaIdOrderByIdAsc(Long rutaId);
}
