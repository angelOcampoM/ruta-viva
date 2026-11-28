package mx.utez.rutaviva.dto;

import java.math.BigDecimal;
import java.util.List;

public record RutaDetalle(Long id, String nombre, String color, BigDecimal tarifa,
                          List<Coordenada> trazo, List<ParadaDto> paradas) {
}
