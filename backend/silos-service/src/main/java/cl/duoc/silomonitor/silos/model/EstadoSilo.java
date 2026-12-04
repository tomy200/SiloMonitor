package cl.duoc.silomonitor.silos.model;

/**
 * Estado del silo según su porcentaje de llenado (las mismas reglas que la app):
 * Normal sobre 30 %, Advertencia entre 20 % y 30 %, Crítico bajo 20 %.
 */
public enum EstadoSilo {
    NORMAL(0),
    ADVERTENCIA(1),
    CRITICO(2);

    public static final double UMBRAL_ADVERTENCIA = 30.0;
    public static final double UMBRAL_CRITICO = 20.0;

    private final int gravedad;

    EstadoSilo(int gravedad) {
        this.gravedad = gravedad;
    }

    public int getGravedad() {
        return gravedad;
    }

    public static EstadoSilo desdePorcentaje(double porcentaje) {
        if (porcentaje < UMBRAL_CRITICO) return CRITICO;
        if (porcentaje <= UMBRAL_ADVERTENCIA) return ADVERTENCIA;
        return NORMAL;
    }
}
