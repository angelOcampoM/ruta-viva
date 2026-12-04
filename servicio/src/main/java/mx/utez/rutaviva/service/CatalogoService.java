package mx.utez.rutaviva.service;

import mx.utez.rutaviva.dto.*;
import mx.utez.rutaviva.model.Parada;
import mx.utez.rutaviva.model.PuntoRuta;
import mx.utez.rutaviva.model.Ruta;
import mx.utez.rutaviva.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/** Altas, cambios y bajas de rutas y paradas. */
@Service
@Transactional
public class CatalogoService {

    /** Un punto del trazo cada ~80 m para que el movimiento y el ETA sean suaves. */
    private static final double PASO_METROS = 80;

    private final RutaRepository rutas;
    private final PuntoRutaRepository puntos;
    private final ParadaRepository paradas;
    private final ReporteRepository reportes;
    private final UsuarioRepository usuarios;

    public CatalogoService(RutaRepository rutas, PuntoRutaRepository puntos, ParadaRepository paradas,
                           ReporteRepository reportes, UsuarioRepository usuarios) {
        this.rutas = rutas;
        this.puntos = puntos;
        this.paradas = paradas;
        this.reportes = reportes;
        this.usuarios = usuarios;
    }

    public RutaResumen crearRuta(RutaRequest req) {
        if (req.trazo() == null) {
            throw new IllegalArgumentException("Dibuja el trazo de la ruta en el mapa");
        }
        Ruta ruta = rutas.save(new Ruta(req.nombre().trim(), req.color(), req.tarifa()));
        guardarTrazo(ruta.getId(), req.trazo());
        return resumen(ruta);
    }

    public RutaResumen editarRuta(Long id, RutaRequest req) {
        Ruta ruta = buscarRuta(id);
        ruta.setNombre(req.nombre().trim());
        ruta.setColor(req.color());
        ruta.setTarifa(req.tarifa());
        if (req.trazo() != null) {
            puntos.borrarDeRuta(id);
            guardarTrazo(id, req.trazo());
        }
        return resumen(ruta);
    }

    /** Borra tambien su trazo, paradas y reportes, y deja sin ruta a sus choferes. */
    public void eliminarRuta(Long id) {
        Ruta ruta = buscarRuta(id);
        usuarios.findByRutaId(id).forEach(u -> u.setRutaId(null));
        puntos.borrarDeRuta(id);
        paradas.deleteAll(paradas.findByRutaIdOrderByIdAsc(id));
        reportes.borrarDeRuta(id);
        rutas.delete(ruta);
    }

    public ParadaDto crearParada(ParadaRequest req) {
        buscarRuta(req.rutaId());
        return RutaService.aDto(paradas.save(new Parada(req.rutaId(), req.nombre().trim(), req.lat(), req.lng())));
    }

    public ParadaDto editarParada(Long id, ParadaRequest req) {
        buscarRuta(req.rutaId());
        Parada p = buscarParada(id);
        p.setRutaId(req.rutaId());
        p.setNombre(req.nombre().trim());
        p.setLat(req.lat());
        p.setLng(req.lng());
        return RutaService.aDto(p);
    }

    public void eliminarParada(Long id) {
        paradas.delete(buscarParada(id));
    }

    private void guardarTrazo(Long rutaId, List<Coordenada> vertices) {
        for (Coordenada c : vertices) {
            if (Math.abs(c.lat()) > 90 || Math.abs(c.lng()) > 180) {
                throw new IllegalArgumentException("El trazo tiene coordenadas fuera de rango");
            }
        }
        List<Coordenada> trazo = Geo.densificar(vertices, PASO_METROS);
        List<PuntoRuta> filas = new ArrayList<>();
        for (int i = 0; i < trazo.size(); i++) {
            filas.add(new PuntoRuta(rutaId, i, trazo.get(i).lat(), trazo.get(i).lng()));
        }
        puntos.saveAll(filas);
    }

    private Ruta buscarRuta(Long id) {
        return rutas.findById(id).orElseThrow(() -> new NoSuchElementException("La ruta " + id + " no existe"));
    }

    private Parada buscarParada(Long id) {
        return paradas.findById(id).orElseThrow(() -> new NoSuchElementException("La parada " + id + " no existe"));
    }

    private static RutaResumen resumen(Ruta r) {
        return new RutaResumen(r.getId(), r.getNombre(), r.getColor(), r.getTarifa());
    }
}
