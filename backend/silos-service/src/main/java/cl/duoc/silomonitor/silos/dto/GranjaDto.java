package cl.duoc.silomonitor.silos.dto;

import cl.duoc.silomonitor.silos.model.Granja;

public record GranjaDto(int id, String nombre, String ubicacion) {

    public static GranjaDto desde(Granja g) {
        return new GranjaDto(g.getId(), g.getNombre(), g.getUbicacion());
    }
}
