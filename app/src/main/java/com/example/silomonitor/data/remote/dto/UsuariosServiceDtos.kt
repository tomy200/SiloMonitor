package com.example.silomonitor.data.remote.dto

/* DTOs del microservicio usuarios-service (mismos nombres de campo que el JSON de Spring Boot). */

/** Cuerpo de POST /api/usuarios/registro. */
data class RegistroRequestDto(
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: String
)

/** Cuerpo de POST /api/usuarios/login. */
data class LoginRequestDto(
    val correo: String,
    val clave: String
)

/** Usuario que entrega el servicio: nunca incluye la contraseña. */
data class UsuarioRemotoDto(
    val correo: String,
    val nombre: String,
    val rol: String,
    val fechaCreacion: Long
)

/** Respuesta de GET /api/estado de usuarios-service. */
data class EstadoUsuariosDto(
    val servicio: String,
    val version: String,
    val estado: String,
    val usuarios: Long
)
