package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.Coordenada;
import mx.utez.rutaviva.dto.ParadaDto;
import mx.utez.rutaviva.dto.RutaDetalle;
import mx.utez.rutaviva.dto.RutaResumen;
import mx.utez.rutaviva.model.Parada;
import mx.utez.rutaviva.model.Ruta;
import mx.utez.rutaviva.repository.ParadaRepository;
import mx.utez.rutaviva.repository.PuntoRutaRepository;
import mx.utez.rutaviva.repository.RutaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class RutaService {

    private final RutaRepository rutas;
    private final PuntoRutaRepository puntos;
    private final ParadaRepository paradas;

    public RutaService(RutaRepository rutas, PuntoRutaRepository puntos, ParadaRepository paradas) {
        this.rutas = rutas;
        this.puntos = puntos;
        this.paradas = paradas;
    }

    public List<RutaResumen> listar() {
        return rutas.findAll().stream()
                .map(r -> new RutaResumen(r.getId(), r.getNombre(), r.getColor(), r.getTarifa()))
                .toList();
    }

    public RutaDetalle detalle(Long id) {
        Ruta r = buscar(id);
        return new RutaDetalle(r.getId(), r.getNombre(), r.getColor(), r.getTarifa(), trazo(id), paradas(id));
    }

    public List<Coordenada> trazo(Long rutaId) {
        return puntos.findByRutaIdOrderByOrdenAsc(rutaId).stream()
                .map(p -> new Coordenada(p.getLat(), p.getLng()))
                .toList();
    }

    public List<ParadaDto> paradas(Long rutaId) {
        return paradas.findByRutaIdOrderByIdAsc(rutaId).stream().map(RutaService::aDto).toList();
    }

    public Ruta buscar(Long id) {
        return rutas.findById(id).orElseThrow(() -> new NoSuchElementException("La ruta " + id + " no existe"));
    }

    public boolean existe(Long id) {
        return rutas.existsById(id);
    }

    static ParadaDto aDto(Parada p) {
        return new ParadaDto(p.getId(), p.getRutaId(), p.getNombre(), p.getLat(), p.getLng());
    }
}
