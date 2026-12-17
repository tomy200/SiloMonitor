package cl.duoc.silomonitor.usuarios.controller;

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

/** Endpoints del microservicio con H2 en memoria (cada prueba se revierte al terminar). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UsuarioControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String REGISTRO_VALIDO =
            "{\"nombre\":\"Ana Rojas\",\"correo\":\"Ana@Granja.cl\",\"clave\":\"Clave1234\",\"rol\":\"OPERARIO\"}";

    @Test
    @DisplayName("GET /api/estado confirma que el servicio está arriba con los 3 usuarios de prueba")
    void estado() throws Exception {
        mvc.perform(get("/api/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicio").value("usuarios-service"))
                .andExpect(jsonPath("$.usuarios").value(3));
    }

    @Test
    @DisplayName("POST /registro crea la cuenta (201), sin devolver la contraseña")
    void registra() throws Exception {
        mvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON).content(REGISTRO_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value("ana@granja.cl"))
                .andExpect(jsonPath("$.rol").value("OPERARIO"))
                .andExpect(jsonPath("$.claveHash").doesNotExist())
                .andExpect(jsonPath("$.clave").doesNotExist());
    }

    @Test
    @DisplayName("Registrar un correo repetido responde 409")
    void registroRepetido() throws Exception {
        mvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON).content(REGISTRO_VALIDO))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON).content(REGISTRO_VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una cuenta con ese correo"));
    }

    @Test
    @DisplayName("Un registro con datos inválidos responde 400 con el error de cada campo")
    void registroInvalido() throws Exception {
        mvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"malo\",\"clave\":\"corta\",\"rol\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").value("Formato de correo inválido"))
                .andExpect(jsonPath("$.errores.rol").value("Selecciona en qué te desempeñarás"))
                .andExpect(jsonPath("$.errores.clave").exists())
                .andExpect(jsonPath("$.errores.nombre").exists());
    }

    @Test
    @DisplayName("POST /login con un usuario de prueba responde 200 con su rol")
    void loginCorrecto() throws Exception {
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\" SUPERVISOR@silomonitor.test \",\"clave\":\"Super1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Carla Muñoz"))
                .andExpect(jsonPath("$.rol").value("SUPERVISOR"));
    }

    @Test
    @DisplayName("POST /login con una clave incorrecta o un correo inexistente responde 401")
    void loginIncorrecto() throws Exception {
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"supervisor@silomonitor.test\",\"clave\":\"otraClave1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"nadie@silomonitor.test\",\"clave\":\"Clave1234\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/usuarios lista y filtra por rol")
    void lista() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/usuarios").param("rol", "JEFATURA"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].correo").value("jefatura@silomonitor.test"));
    }

    @Test
    @DisplayName("PUT cambia el rol y DELETE elimina (204, luego 404)")
    void cambiaRolYElimina() throws Exception {
        mvc.perform(put("/api/usuarios/operario@silomonitor.test/rol")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"SUPERVISOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("SUPERVISOR"));
        mvc.perform(delete("/api/usuarios/operario@silomonitor.test")).andExpect(status().isNoContent());
        mvc.perform(get("/api/usuarios/operario@silomonitor.test")).andExpect(status().isNotFound());
    }
}
