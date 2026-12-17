package cl.duoc.silomonitor.usuarios.exception;

/** Ya hay una cuenta con ese correo (responde 409). */
public class UsuarioExistenteException extends RuntimeException {

    public UsuarioExistenteException() {
        super("Ya existe una cuenta con ese correo");
    }
}
