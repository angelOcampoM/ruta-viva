package mx.utez.rutaviva.config;

import mx.utez.rutaviva.dto.Coordenada;
import mx.utez.rutaviva.dto.ParadaRequest;
import mx.utez.rutaviva.dto.RutaRequest;
import mx.utez.rutaviva.repository.RutaRepository;
import mx.utez.rutaviva.service.CatalogoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;

/**
 * Rutas de ejemplo con trazos APROXIMADOS. Solo se cargan con ENV_DATOS_EJEMPLO=true
 * (local y test). En prod las rutas las da de alta el SuperAdmin desde su panel.
 */
@Component
@ConditionalOnProperty(name = "rutaviva.datos-ejemplo", havingValue = "true")
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final RutaRepository rutas;
    private final CatalogoService catalogo;

    public DataLoader(RutaRepository rutas, CatalogoService catalogo) {
        this.rutas = rutas;
        this.catalogo = catalogo;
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

    /** Crea la ruta y una parada en los vertices 0, 2, 4 y 6. */
    private void crear(String nombre, String color, String tarifa, double[][] vertices, String[] nombresParadas) {
        var trazo = Arrays.stream(vertices).map(v -> new Coordenada(v[0], v[1])).toList();
        Long rutaId = catalogo.crearRuta(new RutaRequest(nombre, color, new BigDecimal(tarifa), trazo)).id();
        for (int i = 0; i < nombresParadas.length; i++) {
            double[] v = vertices[Math.min(i * 2, vertices.length - 1)];
            catalogo.crearParada(new ParadaRequest(rutaId, nombresParadas[i], v[0], v[1]));
        }
    }
}
