# usuarios-service — Microservicio de usuarios

Segundo microservicio **Spring Boot 3 (Java 17)** de SiloMonitor. Se encarga del **registro, el inicio de sesión y los roles** (operario, supervisor y jefatura). Funciona aparte de `silos-service`: tiene **su propio puerto (8081) y su propia base de datos**.

## Cómo iniciarlo (Windows)

1. Doble clic en **`iniciar-servidor.bat`**, o desde la Terminal de Android Studio: `cd backend\usuarios-service` y luego `.\iniciar-servidor.bat`.
2. Espera `Started UsuariosServiceApplication` y abre <http://localhost:8081/api/estado> → `"estado":"OK"`.
3. Para el celular por cable: `..\conectar-celular.bat` (redirige los puertos 8080 y 8081).

## Arquitectura (por capas)

```
controller/   →  UsuarioController (rutas /api/usuarios) y EstadoController
service/      →  UsuarioService: registro, login, roles (reglas de negocio)
repository/   →  UsuarioRepository (Spring Data JPA)
model/        →  Usuario (tabla usuarios) y Rol (enum)
dto/          →  RegistroRequest, LoginRequest, CambioRolRequest, UsuarioDto, ErrorDto
exception/    →  401 credenciales, 404 no existe, 409 correo repetido + ManejadorErrores
config/       →  BCrypt y los 3 usuarios de prueba
```

## Endpoints

| Método | Ruta | Qué hace | Respuestas |
|---|---|---|---|
| GET | `/api/estado` | Estado del servicio | 200 |
| POST | `/api/usuarios/registro` | Crea una cuenta `{nombre, correo, clave, rol}` | 201 · 400 · 409 |
| POST | `/api/usuarios/login` | Inicia sesión `{correo, clave}` | 200 · 400 · 401 |
| GET | `/api/usuarios` · `?rol=SUPERVISOR` | Lista los usuarios (sin contraseñas) | 200 |
| GET | `/api/usuarios/{correo}` | Un usuario | 200 · 404 |
| PUT | `/api/usuarios/{correo}/rol` | Cambia el rol `{rol}` | 200 · 400 · 404 |
| DELETE | `/api/usuarios/{correo}` | Elimina la cuenta | 204 · 404 |

## Seguridad

- Las contraseñas se guardan con **BCrypt** (`spring-security-crypto`), nunca en texto plano. **Ninguna respuesta incluye la clave ni su hash.**
- El mensaje de error del login es el mismo si falla el correo o la clave (*"Correo o contraseña incorrectos"*), para no revelar qué correos existen.
- El correo se normaliza (sin espacios y en minúsculas), así el login no distingue mayúsculas.
- Las validaciones de registro son las mismas de la app: nombre y apellido, correo válido, clave de 8 o más caracteres con letras y números, y rol obligatorio.

## Base de datos

H2 en archivo `data/usuariosdb.mv.db`. La primera vez se cargan los 3 usuarios de prueba (`operario@`, `supervisor@` y `jefatura@silomonitor.test`). Consola: <http://localhost:8081/h2-console> (JDBC URL `jdbc:h2:file:./data/usuariosdb;AUTO_SERVER=TRUE`, usuario `sa`).

## Pruebas

`mvnw.cmd test` → **11 pruebas** con JUnit 5: `UsuarioControllerTest` (8, con MockMvc: registro, 409, 400, login 200/401, listar, cambiar rol, eliminar) y `UsuarioServiceTest` (3, con Mockito: cifrado BCrypt, correo repetido y login).
