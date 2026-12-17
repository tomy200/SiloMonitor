package cl.duoc.silomonitor.usuarios.exception;

/** Correo o contraseña incorrectos (responde 401). El mensaje no revela cuál de los dos falló. */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException() {
        super("Correo o contraseña incorrectos");
    }
}
