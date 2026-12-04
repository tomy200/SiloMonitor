package cl.duoc.silomonitor.silos.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Pruebas de los endpoints REST con la base H2 real (cada prueba se revierte al terminar). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SiloControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("GET /api/silos entrega los 12 silos de demostración")
    void listaLosSilos() throws Exception {
        mvc.perform(get("/api/silos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(12)))
                .andExpect(jsonPath("$[0].id").value("A-01"));
    }

    @Test
    @DisplayName("GET /api/silos?granjaId=1 filtra por granja")
    void filtraPorGranja() throws Exception {
        mvc.perform(get("/api/silos").param("granjaId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    @DisplayName("GET de un silo inexistente responde 404")
    void siloInexistente() throws Exception {
        mvc.perform(get("/api/silos/X-99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe el silo X-99"));
    }

    @Test
    @DisplayName("POST de una carga válida responde 201 y sube el nivel")
    void registraCarga() throws Exception {
        // P-04: 25.000 kg de capacidad al 15 % (3.750 kg)
        mvc.perform(post("/api/silos/P-04/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"CARGA\",\"cantidadKg\":10000,\"usuario\":\"Juan Pérez\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.silo.nivelKg").value(13750.0))
                .andExpect(jsonPath("$.silo.estado").value("NORMAL"))
                .andExpect(jsonPath("$.movimiento.tipo").value("CARGA"));
    }

    @Test
    @DisplayName("POST que supera la capacidad responde 422")
    void cargaSobreCapacidad() throws Exception {
        mvc.perform(post("/api/silos/P-04/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"CARGA\",\"cantidadKg\":50000,\"usuario\":\"Juan Pérez\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("POST con datos inválidos responde 400 con el error de cada campo")
    void datosInvalidos() throws Exception {
        mvc.perform(post("/api/silos/P-04/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"CARGA\",\"cantidadKg\":-5,\"usuario\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.cantidadKg").value("La cantidad debe ser mayor a 0"))
                .andExpect(jsonPath("$.errores.usuario").exists());
    }

    @Test
    @DisplayName("Una descarga sin motivo responde 422")
    void descargaSinMotivo() throws Exception {
        mvc.perform(post("/api/silos/P-01/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"DESCARGA\",\"cantidadKg\":100,\"usuario\":\"Juan Pérez\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("PUT edita nombre, alimento, capacidad y consumo del silo")
    void actualizaSilo() throws Exception {
        mvc.perform(put("/api/silos/P-01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Silo norte\",\"tipoAlimento\":\"Pre-inicio\",\"capacidadKg\":20000,\"consumoDiarioKg\":800}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Silo norte"))
                .andExpect(jsonPath("$.tipoAlimento").value("Pre-inicio"))
                .andExpect(jsonPath("$.capacidadKg").value(20000.0))
                .andExpect(jsonPath("$.consumoDiarioKg").value(800.0));
    }

    @Test
    @DisplayName("PUT no deja una capacidad menor que el alimento que hay (422)")
    void capacidadMenorQueNivel() throws Exception {
        // P-01: 18.000 kg al 72 % (12.960 kg)
        mvc.perform(put("/api/silos/P-01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Silo P-01\",\"tipoAlimento\":\"Inicio\",\"capacidadKg\":5000,\"consumoDiarioKg\":800}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("POST /api/silos crea un silo y luego aparece en la lista")
    void creaSilo() throws Exception {
        mvc.perform(post("/api/silos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"P-05\",\"granjaId\":1,\"nombre\":\"Silo P-05\",\"tipoAlimento\":\"Inicio\",\"capacidadKg\":10000,\"nivelKg\":5000,\"consumoDiarioKg\":400}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.porcentaje").value(50.0))
                .andExpect(jsonPath("$.estado").value("NORMAL"));
        mvc.perform(get("/api/silos")).andExpect(jsonPath("$", hasSize(13)));
    }

    @Test
    @DisplayName("POST con un código repetido responde 409 y con formato inválido 400")
    void creaSiloInvalido() throws Exception {
        mvc.perform(post("/api/silos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"P-01\",\"granjaId\":1,\"nombre\":\"Repetido\",\"tipoAlimento\":\"Inicio\",\"capacidadKg\":10000,\"nivelKg\":5000,\"consumoDiarioKg\":400}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/silos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"silo5\",\"granjaId\":1,\"nombre\":\"X\",\"tipoAlimento\":\"Inicio\",\"capacidadKg\":10000,\"nivelKg\":5000,\"consumoDiarioKg\":400}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.id").exists());
    }

    @Test
    @DisplayName("DELETE /api/silos/{id} elimina el silo (204) y después ya no existe (404)")
    void eliminaSilo() throws Exception {
        mvc.perform(delete("/api/silos/A-01")).andExpect(status().isNoContent());
        mvc.perform(get("/api/silos/A-01")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/silos/A-01")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Las alertas activas se pueden atender (PUT) y eliminar (DELETE)")
    void atiendeYEliminaAlerta() throws Exception {
        String json = mvc.perform(get("/api/alertas").param("activas", "true"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(json.replaceAll("^\\[\\{\"id\":(\\d+).*$", "$1"));

        mvc.perform(put("/api/alertas/" + id + "/atender")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"Carla Muñoz\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atendida").value(true));

        mvc.perform(delete("/api/alertas/" + id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/alertas/" + id)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Reiniciar la simulación vuelve a los 12 silos de demostración")
    void reiniciaDatos() throws Exception {
        mvc.perform(delete("/api/silos/A-01")).andExpect(status().isNoContent());
        mvc.perform(post("/api/simulacion/reiniciar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.silos").value(12));
        mvc.perform(get("/api/silos/A-01")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/estado confirma que el servicio está arriba")
    void estado() throws Exception {
        mvc.perform(get("/api/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("OK"))
                .andExpect(jsonPath("$.silos").value(12));
    }
}
