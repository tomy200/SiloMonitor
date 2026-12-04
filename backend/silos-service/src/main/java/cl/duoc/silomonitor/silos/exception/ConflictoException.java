package cl.duoc.silomonitor.silos.exception;

/** Se lanza cuando se intenta crear algo que ya existe (responde 409). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
