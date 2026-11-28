package mx.utez.rutaviva.model;

import jakarta.persistence.*;

@Entity
@Table(name = "parada")
public class Parada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ruta_id", nullable = false)
    private Long rutaId;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false)
    private Double lat;

    @Column(nullable = false)
    private Double lng;

    public Parada() {
    }

    public Parada(Long rutaId, String nombre, Double lat, Double lng) {
        this.rutaId = rutaId;
        this.nombre = nombre;
        this.lat = lat;
        this.lng = lng;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRutaId() { return rutaId; }
    public void setRutaId(Long rutaId) { this.rutaId = rutaId; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
}
