package mx.utez.rutaviva.config;

import mx.utez.rutaviva.dto.Coordenada;
import mx.utez.rutaviva.model.Parada;
import mx.utez.rutaviva.model.PuntoRuta;
import mx.utez.rutaviva.model.Ruta;
import mx.utez.rutaviva.repository.ParadaRepository;
import mx.utez.rutaviva.repository.PuntoRutaRepository;
import mx.utez.rutaviva.repository.RutaRepository;
import mx.utez.rutaviva.service.Geo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Carga 3 rutas de ejemplo la primera vez que arranca (si la tabla ruta esta vacia).
 *
 * OJO: los trazos son APROXIMADOS, solo para probar. Reemplacenlos por los trazos reales:
 * dibujen cada ruta en https://geojson.io, copien las coordenadas y pongan aqui
 * los vertices como {lat, lng}.
 */
@Component
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);
    /** Un punto del trazo cada ~80 m para que el movimiento y el ETA sean suaves. */
    private static final double PASO_METROS = 80;

    private final RutaRepository rutas;
    private final PuntoRutaRepository puntos;
    private final ParadaRepository paradas;

    public DataLoader(RutaRepository rutas, PuntoRutaRepository puntos, ParadaRepository paradas) {
        this.rutas = rutas;
        this.puntos = puntos;
        this.paradas = paradas;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (rutas.count() > 0) {
            return;
        }
        log.info("Base vacia: cargando rutas de ejemplo");

        crear("Ruta 1 Centro - Buenavista", "#e4572e", "13.00",
                new double[][]{
                        {18.9210, -99.2340}, {18.9265, -99.2330}, {18.9320, -99.2335},
                        {18.9380, -99.2350}, {18.9440, -99.2355}, {18.9500, -99.2350}, {18.9560, -99.2345}},
                new String[]{"Centro", "Calle 2", "Avenida norte", "Buenavista"});

        crear("Ruta 2 Centro - Jiutepec", "#2e86ab", "13.00",
                new double[][]{
                        {18.9210, -99.2340}, {18.9180, -99.2250}, {18.9120, -99.2150},
                        {18.9050, -99.2050}, {18.8980, -99.1950}, {18.8900, -99.1850}, {18.8820, -99.1780}},
                new String[]{"Centro", "Oriente", "Civac", "Jiutepec"});

        crear("Ruta 3 Centro - Temixco", "#3bb273", "13.00",
                new double[][]{
                        {18.9210, -99.2340}, {18.9130, -99.2350}, {18.9030, -99.2365},
                        {18.8900, -99.2360}, {18.8780, -99.2340}, {18.8650, -99.2320}, {18.8530, -99.2310}},
                new String[]{"Centro", "Sur", "Acatlipa", "Temixco"});
    }

    /**
     * Crea la ruta, su trazo densificado y una parada en los vertices 0, 2, 4 y 6.
     */
    private void crear(String nombre, String color, String tarifa, double[][] vertices, String[] nombresParadas) {
        Ruta ruta = rutas.save(new Ruta(nombre, color, new BigDecimal(tarifa)));

        List<Coordenada> base = new ArrayList<>();
        for (double[] v : vertices) {
            base.add(new Coordenada(v[0], v[1]));
        }
        List<Coordenada> trazo = Geo.densificar(base, PASO_METROS);
        List<PuntoRuta> filas = new ArrayList<>();
        for (int i = 0; i < trazo.size(); i++) {
            filas.add(new PuntoRuta(ruta.getId(), i, trazo.get(i).lat(), trazo.get(i).lng()));
        }
        puntos.saveAll(filas);

        for (int i = 0; i < nombresParadas.length; i++) {
            double[] v = vertices[Math.min(i * 2, vertices.length - 1)];
            paradas.save(new Parada(ruta.getId(), nombresParadas[i], v[0], v[1]));
        }
        log.info("Ruta '{}' creada con {} puntos y {} paradas", nombre, trazo.size(), nombresParadas.length);
    }
}
