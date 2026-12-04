package cl.duoc.silomonitor.silos.dto;

import cl.duoc.silomonitor.silos.model.EstadoSilo;
import cl.duoc.silomonitor.silos.model.Silo;

/** Lo que el microservicio entrega de cada silo (JSON). */
public record SiloDto(
        String id,
        int granjaId,
        String granjaNombre,
        String nombre,
        String tipoAlimento,
        double capacidadKg,
        double nivelKg,
        double consumoDiarioKg,
        double porcentaje,
        EstadoSilo estado,
        long ultimaActualizacion
) {
    public static SiloDto desde(Silo silo) {
        return new SiloDto(
                silo.getId(),
                silo.getGranja().getId(),
                silo.getGranja().getNombre(),
                silo.getNombre(),
                silo.getTipoAlimento(),
                silo.getCapacidadKg(),
                silo.getNivelKg(),
                silo.getConsumoDiarioKg(),
                silo.getPorcentaje(),
                silo.getEstado(),
                silo.getUltimaActualizacion()
        );
    }
}
