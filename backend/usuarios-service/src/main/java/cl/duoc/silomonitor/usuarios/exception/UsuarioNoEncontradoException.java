package cl.duoc.silomonitor.usuarios.exception;

/** No existe el usuario pedido (responde 404). */
public class UsuarioNoEncontradoException extends RuntimeException {

    public UsuarioNoEncontradoException(String correo) {
        super("No existe el usuario " + correo);
    }
}
