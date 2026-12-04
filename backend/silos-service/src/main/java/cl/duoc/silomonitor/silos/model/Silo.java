package cl.duoc.silomonitor.silos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Silo de alimento. El porcentaje y el estado se calculan, no se guardan. */
@Entity
@Table(name = "silos")
public class Silo {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "granja_id")
    private Granja granja;

    private String nombre;
    private String tipoAlimento;
    private double capacidadKg;
    private double nivelKg;
    private double consumoDiarioKg;
    private long ultimaActualizacion;

    protected Silo() {
        // requerido por JPA
    }

    public Silo(String id, Granja granja, String nombre, String tipoAlimento,
                double capacidadKg, double nivelKg, double consumoDiarioKg, long ultimaActualizacion) {
        this.id = id;
        this.granja = granja;
        this.nombre = nombre;
        this.tipoAlimento = tipoAlimento;
        this.capacidadKg = capacidadKg;
        this.nivelKg = nivelKg;
        this.consumoDiarioKg = consumoDiarioKg;
        this.ultimaActualizacion = ultimaActualizacion;
    }

    /** Porcentaje de llenado entre 0 y 100. */
    public double getPorcentaje() {
        if (capacidadKg <= 0) return 0.0;
        return Math.max(0.0, Math.min(100.0, nivelKg * 100.0 / capacidadKg));
    }

    public EstadoSilo getEstado() {
        return EstadoSilo.desdePorcentaje(getPorcentaje());
    }

    public String getId() { return id; }
    public Granja getGranja() { return granja; }
    public String getNombre() { return nombre; }
    public String getTipoAlimento() { return tipoAlimento; }
    public double getCapacidadKg() { return capacidadKg; }
    public double getNivelKg() { return nivelKg; }
    public double getConsumoDiarioKg() { return consumoDiarioKg; }
    public long getUltimaActualizacion() { return ultimaActualizacion; }

    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setCapacidadKg(double capacidadKg) { this.capacidadKg = capacidadKg; }
    public void setTipoAlimento(String tipoAlimento) { this.tipoAlimento = tipoAlimento; }
    public void setNivelKg(double nivelKg) { this.nivelKg = nivelKg; }
    public void setConsumoDiarioKg(double consumoDiarioKg) { this.consumoDiarioKg = consumoDiarioKg; }
    public void setUltimaActualizacion(long ultimaActualizacion) { this.ultimaActualizacion = ultimaActualizacion; }
}
