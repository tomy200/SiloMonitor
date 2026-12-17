package cl.duoc.silomonitor.usuarios.dto;

import cl.duoc.silomonitor.usuarios.model.Rol;
import cl.duoc.silomonitor.usuarios.model.Usuario;

/** Lo que el servicio entrega de un usuario: nunca incluye la contraseña ni su hash. */
public record UsuarioDto(String correo, String nombre, Rol rol, long fechaCreacion) {

    public static UsuarioDto desde(Usuario u) {
        return new UsuarioDto(u.getCorreo(), u.getNombre(), u.getRol(), u.getFechaCreacion());
    }
}
