package mx.utez.rutaviva.model;

import jakarta.persistence.*;

/** Un punto del trazo de la ruta. El trazo se dibuja uniendo los puntos por "orden". */
@Entity
@Table(name = "punto_ruta", indexes = @Index(name = "idx_punto_ruta", columnList = "ruta_id, orden"))
public class PuntoRuta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ruta_id", nullable = false)
    private Long rutaId;

    @Column(nullable = false)
    private Integer orden;

    @Column(nullable = false)
    private Double lat;

    @Column(nullable = false)
    private Double lng;

    public PuntoRuta() {
    }

    public PuntoRuta(Long rutaId, Integer orden, Double lat, Double lng) {
        this.rutaId = rutaId;
        this.orden = orden;
        this.lat = lat;
        this.lng = lng;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRutaId() { return rutaId; }
    public void setRutaId(Long rutaId) { this.rutaId = rutaId; }
    public Integer getOrden() { return orden; }
    public void setOrden(Integer orden) { this.orden = orden; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
}
