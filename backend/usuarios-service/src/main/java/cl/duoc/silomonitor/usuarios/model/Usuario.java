package cl.duoc.silomonitor.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla de usuarios. La contraseña nunca se guarda en texto plano: solo su hash BCrypt. */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    private String correo;

    private String nombre;

    @Enumerated(EnumType.STRING)
    private Rol rol;

    @Column(name = "clave_hash", nullable = false)
    private String claveHash;

    private long fechaCreacion;

    protected Usuario() {
        // requerido por JPA
    }

    public Usuario(String correo, String nombre, Rol rol, String claveHash, long fechaCreacion) {
        this.correo = correo;
        this.nombre = nombre;
        this.rol = rol;
        this.claveHash = claveHash;
        this.fechaCreacion = fechaCreacion;
    }

    public String getCorreo() { return correo; }
    public String getNombre() { return nombre; }
    public Rol getRol() { return rol; }
    public String getClaveHash() { return claveHash; }
    public long getFechaCreacion() { return fechaCreacion; }

    public void setRol(Rol rol) { this.rol = rol; }
}
