package cl.duoc.silomonitor.silos.exception;

/** Se lanza cuando no existe el silo o la alerta pedida (responde 404). */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
