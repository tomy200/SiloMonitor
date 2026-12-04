package cl.duoc.silomonitor.silos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Alerta generada cuando un silo empeora de estado (Normal → Advertencia → Crítico). */
@Entity
@Table(name = "alertas")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String siloId;

    @Enumerated(EnumType.STRING)
    private EstadoSilo nivel;

    private double porcentaje;
    private String mensaje;
    private long fecha;
    private boolean atendida;
    private String atendidaPor;
    private Long fechaAtencion;

    protected Alerta() {
        // requerido por JPA
    }

    public Alerta(String siloId, EstadoSilo nivel, double porcentaje, String mensaje, long fecha) {
        this.siloId = siloId;
        this.nivel = nivel;
        this.porcentaje = porcentaje;
        this.mensaje = mensaje;
        this.fecha = fecha;
    }

    public void atender(String usuario, long fecha) {
        this.atendida = true;
        this.atendidaPor = usuario;
        this.fechaAtencion = fecha;
    }

    public Long getId() { return id; }
    public String getSiloId() { return siloId; }
    public EstadoSilo getNivel() { return nivel; }
    public double getPorcentaje() { return porcentaje; }
    public String getMensaje() { return mensaje; }
    public long getFecha() { return fecha; }
    public boolean isAtendida() { return atendida; }
    public String getAtendidaPor() { return atendidaPor; }
    public Long getFechaAtencion() { return fechaAtencion; }
}
