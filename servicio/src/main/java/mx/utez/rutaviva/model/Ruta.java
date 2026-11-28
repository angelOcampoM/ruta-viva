package mx.utez.rutaviva.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "ruta")
public class Ruta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    /** Color en hexadecimal para dibujar la ruta, ej. #e4572e */
    @Column(nullable = false, length = 7)
    private String color;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal tarifa;

    public Ruta() {
    }

    public Ruta(String nombre, String color, BigDecimal tarifa) {
        this.nombre = nombre;
        this.color = color;
        this.tarifa = tarifa;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public BigDecimal getTarifa() { return tarifa; }
    public void setTarifa(BigDecimal tarifa) { this.tarifa = tarifa; }
}
