package cl.duoc.silomonitor.silos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Registro de una carga, descarga o consumo de alimento. */
@Entity
@Table(name = "movimientos")
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String siloId;

    @Enumerated(EnumType.STRING)
    private TipoMovimiento tipo;

    private double cantidadKg;
    private double nivelResultanteKg;
    private long fecha;
    private String observacion;
    private String usuario;

    protected Movimiento() {
        // requerido por JPA
    }

    public Movimiento(String siloId, TipoMovimiento tipo, double cantidadKg, double nivelResultanteKg,
                      long fecha, String observacion, String usuario) {
        this.siloId = siloId;
        this.tipo = tipo;
        this.cantidadKg = cantidadKg;
        this.nivelResultanteKg = nivelResultanteKg;
        this.fecha = fecha;
        this.observacion = observacion;
        this.usuario = usuario;
    }

    public Long getId() { return id; }
    public String getSiloId() { return siloId; }
    public TipoMovimiento getTipo() { return tipo; }
    public double getCantidadKg() { return cantidadKg; }
    public double getNivelResultanteKg() { return nivelResultanteKg; }
    public long getFecha() { return fecha; }
    public String getObservacion() { return observacion; }
    public String getUsuario() { return usuario; }
}
