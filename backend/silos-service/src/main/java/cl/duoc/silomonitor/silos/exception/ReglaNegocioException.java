package cl.duoc.silomonitor.silos.exception;

/** Se lanza cuando un dato es válido en formato pero rompe una regla del negocio (responde 422). */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
