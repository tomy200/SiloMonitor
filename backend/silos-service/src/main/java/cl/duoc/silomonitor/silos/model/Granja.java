package cl.duoc.silomonitor.silos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Granja que contiene silos. */
@Entity
@Table(name = "granjas")
public class Granja {

    @Id
    private Integer id;
    private String nombre;
    private String ubicacion;

    protected Granja() {
        // requerido por JPA
    }

    public Granja(Integer id, String nombre, String ubicacion) {
        this.id = id;
        this.nombre = nombre;
        this.ubicacion = ubicacion;
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getUbicacion() { return ubicacion; }
}
