# Documentación técnica — SiloMonitor

**Versión 3.0 (Evaluación Final Transversal)** · DSY1105 Desarrollo de Aplicaciones Móviles · Sección 003D · Duoc UC
Equipo: Tomás González Llanos y Antonio Espinoza · Docente: Fernando Sepúlveda Campos

---

## 1. Qué cubre esta versión

La versión 2.0 integra lo de la Experiencia 2 (diseño, formularios, navegación, estado, almacenamiento local y recursos nativos) con lo de la Experiencia 3:

| Requisito (Evaluación Parcial 4) | Implementación | Archivos principales |
|---|---|---|
| Diseño visual funcional con Material 3 | Tema claro/oscuro propio, colores por estado del silo, tarjetas, chips y barras de navegación M3. | `ui/theme/`, `ui/components/` |
| Formularios validados | Login, registro, movimientos, incidencias y **dirección del servidor**. Las reglas están en `Validadores` y la UI solo muestra el error. | `domain/validation/Validadores.kt`, `ui/components/CampoFormulario.kt` |
| Navegación fluida | `sealed class Screen`, `NavHost` con transiciones, barra inferior o lateral según el tamaño de pantalla. | `navigation/` |
| Gestión de estado | `UiState` por pantalla con `StateFlow`; `ClimaUiState` (Cargando / Éxito / Error) para la API. | `model/`, `viewmodel/` |
| Almacenamiento local | **Room** (silos, movimientos, alertas, incidencias, usuarios) y **DataStore** (sesión, preferencias y dirección del servidor). La app funciona sin conexión. | `data/local/`, `data/preferences/` |
| **Consumo de APIs externas** | Clima actual de cada granja con la API pública **Open-Meteo** (Retrofit + Gson), con recomendaciones para el cuidado del alimento. | `data/remote/ClimaApiService.kt`, `repository/ClimaRepository.kt`, `ui/components/ClimaCard.kt` |
| **Conexión con microservicios Spring Boot** | Microservicio **`silos-service`** (Spring Boot 3 + JPA + H2 en archivo). La app hace el **CRUD completo de silos** (GET, POST, PUT y DELETE desde *Administrar silos*), sincroniza niveles y envía movimientos. | `backend/silos-service/`, `data/remote/SilosApiService.kt`, `data/remote/MonitoreoRemoto.kt`, `repository/AdminSilosRepository.kt`, `ui/screens/administrar/` |
| **Pruebas unitarias (≥ 80 % de la lógica)** | App: **147** pruebas (Kotest + MockK + corrutinas, Robolectric y JUnit 4) con **97,3 % de cobertura de líneas** medida con **Kover**, más **3** pruebas de interfaz (Compose UI Test). Microservicios: **18 + 11** pruebas (JUnit 5, MockMvc y Mockito). | `app/src/test/`, `app/src/androidTest/`, `backend/silos-service/src/test/` |
| **Generación de APK firmado** | `firma/silomonitor.jks` + `keystore.properties` + `signingConfigs`. APK firmado y verificado en `entrega/`. | `app/build.gradle.kts`, `firma/`, `entrega/`, [`FIRMA_APK.md`](FIRMA_APK.md) |
| **POO: herencia y polimorfismo** *(EFT)* | Clase abstracta `ReglaMovimiento` con subclases `ReglaCarga`, `ReglaSalida` (abstracta), `ReglaDescarga` y `ReglaConsumo`, usadas por polimorfismo en las validaciones, el cálculo del nivel y el repositorio. Jerarquía de excepciones `SiloMonitorException`. | `domain/movimientos/`, `domain/errores/` |
| **Segundo microservicio** *(EFT)* | **`usuarios-service`** (Spring Boot, puerto 8081, su propia H2): registro, login y roles con BCrypt. La app inicia sesión y se registra contra él. | `backend/usuarios-service/`, `data/remote/UsuariosRemoto.kt`, `repository/UsuarioRepository.kt` |
| **Documentación técnica** | Este documento, el README del microservicio y la guía de firma. | `docs/`, `backend/silos-service/README.md` |

---

## 2. Arquitectura general

```
┌──────────────────────── App Android (Kotlin + Compose) ────────────────────────┐
│                                                                                 │
│  UI (Compose) ──observa──▶ ViewModel (StateFlow) ──usa──▶ Repository            │
│                                                            │                    │
│                         ┌──────────────────┬───────────────┼──────────────┐     │
│                         ▼                  ▼               ▼              ▼     │
│                  Room + DataStore    MonitoreoRemoto   ClimaRepository  API      │
│                  (datos offline)     (Retrofit)        (Retrofit)       simulada │
└──────────────────────────────────────────┬───────────────────┬─────────────────┘
                                           │ HTTP + JSON        │ HTTPS + JSON
                                           ▼                    ▼
          ┌──────────────────────────┐ ┌──────────────────────────┐ ┌──────────────────┐
          │ silos-service  :8080     │ │ usuarios-service  :8081  │ │ Open-Meteo       │
          │ silos, movimientos,      │ │ registro, login, roles   │ │ (API externa)    │
          │ alertas · H2 propia      │ │ BCrypt · H2 propia       │ └──────────────────┘
          └──────────────────────────┘ └──────────────────────────┘
```

- **MVVM:** la pantalla solo dibuja el estado; el ViewModel tiene la lógica de la pantalla; el Repository decide de dónde salen los datos.
- **Inyección manual de dependencias:** `ContenedorApp` crea una sola vez la base de datos, los clientes Retrofit y los repositorios.
- **Room es la fuente local:** las pantallas siempre leen de Room. La red solo actualiza Room, por eso la app sigue funcionando sin conexión.

### Estructura de carpetas (lo nuevo está marcado con ★)

```
app/src/main/java/com/example/silomonitor/
├── data/
│   ├── local/                 # Room
│   ├── preferences/           # DataStore (★ usarServidor, urlServidor)
│   └── remote/
│       ├── SiloApiSimulada.kt      # modo demo sin servidor
│       ├── ★ SilosApiService.kt    # interfaz Retrofit del microservicio
│       ├── ★ ClimaApiService.kt    # interfaz Retrofit de Open-Meteo
│       ├── ★ RetrofitInstance.kt   # clientes Retrofit + OkHttp
│       ├── ★ MonitoreoRemoto.kt    # llamadas al microservicio y manejo de errores
│       └── ★ dto/                  # objetos JSON
├── domain/                    # reglas puras (★ CalculosClima)
├── model/                     # ★ Clima.kt (ClimaUiState), ★ ServidorUiState.kt
├── repository/                # SiloRepository (★ usa el microservicio), ★ ClimaRepository
├── viewmodel/                 # ★ ClimaViewModel, ★ ServidorViewModel
└── ui/                        # ★ ClimaCard, ★ perfil/TarjetaServidor
backend/silos-service/         # ★ microservicio Spring Boot
```

---

## 3. Programación orientada a objetos

### Herencia y polimorfismo en las reglas de movimiento

Antes, el tipo de movimiento se resolvía con `if`/`when` repartidos por la app. Ahora cada tipo es una **clase** que sabe aplicarse y validarse:

```
                    ReglaMovimiento  (abstract)
                    ├─ aplicar(nivel, cantidad)          ← abstracto
                    ├─ maximoPermitido(nivel, capacidad) ← abstracto
                    ├─ mensajeExceso(máximo)             ← abstracto (protected)
                    ├─ exigeObservacion = false          ← open (se puede sobrescribir)
                    ├─ validar(...)  / verificar(...)    ← método plantilla común
                    │
        ┌───────────┴──────────────┐
   ReglaCarga (object)       ReglaSalida (abstract)   ← resta alimento, máximo = disponible
   suma · máximo = libre       ├─ ReglaDescarga (object)  ← override exigeObservacion = true
                               └─ ReglaConsumo  (object)
```

- **Herencia:** `ReglaDescarga` y `ReglaConsumo` heredan el comportamiento de `ReglaSalida`, que a su vez hereda de `ReglaMovimiento`. Así no se repite el código de "restar y no superar lo disponible".
- **Polimorfismo:** `ReglaMovimiento.para(tipo)` entrega la subclase, y quien la usa solo conoce el tipo base:
  - `CalculosSilo.nivelResultante` → `regla.aplicar(...)`
  - `Validadores.validarCantidad` → `regla.validar(...)`
  - `MovimientoUiState.observacionObligatoria` → `regla.exigeObservacion`
  - `SiloRepository` → `regla.verificar(...)`, que lanza `ReglaNegocioException`
- **Encapsulamiento:** `mensajeExceso` es `protected`: solo lo usan la clase y sus hijas.
- **Para agregar un tipo nuevo** (por ejemplo, un traspaso entre silos), basta con crear otra subclase y no hay que tocar las pantallas.

### Jerarquía de excepciones

```
Exception
└─ SiloMonitorException (abstract) · titulo (abstracto)
   ├─ ReglaNegocioException      → "Regla de negocio"
   ├─ ServidorRechazoException   → "El servidor rechazó la operación (código)"
   └─ AutenticacionException     → "Autenticación"
```

Los errores se manejan con **try-catch específicos**. Por ejemplo, en `SiloRepository.registrarMovimiento`:
- `ServidorRechazoException` → no se guarda y se muestra el mensaje del servidor;
- `IOException` → se guarda solo en el teléfono y se avisa;
- `CancellationException` → se relanza, para no romper las corrutinas.

En todos los casos se muestra un mensaje claro en la interfaz. Las pruebas están en `app/src/test/.../poo/ReglaMovimientoTest.kt`.

## 4. Microservicio `usuarios-service`

Es el segundo microservicio (**puerto 8081, con su propia base H2**). Separa la gestión de cuentas de la de silos: cada servicio se puede iniciar, probar y modificar por su cuenta. El detalle está en [`backend/usuarios-service/README.md`](../backend/usuarios-service/README.md).

| Uso en la app | Petición | Interfaz Retrofit |
|---|---|---|
| Login | `POST /api/usuarios/login` | `UsuariosApiService.login()` |
| Registro | `POST /api/usuarios/registro` | `UsuariosApiService.registrar()` |
| Perfil → *Probar conexión* | `GET /api/estado` | `UsuariosApiService.estado()` |

**Flujo del login** (`UsuarioRepository.autenticar`):
```
Formulario validado ─▶ POST /api/usuarios/login
                         ├─ 200 ─────────────▶ copia el usuario en Room (para entrar sin conexión) y guarda la sesión
                         ├─ 401 ─────────────▶ "Correo o contraseña incorrectos" (no se usa la copia local)
                         └─ sin conexión ────▶ se valida con la copia guardada en el teléfono
```
**Registro:** con el microservicio activo, la cuenta **se crea en el servidor**. Un **409** muestra *"Ya existe una cuenta con ese correo"*. Sin conexión se avisa que el servidor no responde, para que no queden cuentas que el servidor no conoce.

**Seguridad:** el servidor guarda las contraseñas con **BCrypt** y nunca las devuelve. El mensaje de error del login no revela si el correo existe.

## 5. Conexión con el microservicio `silos-service`

El microservicio cumple el papel del **sistema de monitoreo** del caso: guarda el nivel oficial de cada silo y simula los sensores, descontando el consumo cada minuto. El detalle de los endpoints está en [`backend/silos-service/README.md`](../backend/silos-service/README.md).

### Endpoints que usa la app

| Uso en la app | Petición | Interfaz Retrofit |
|---|---|---|
| Perfil → *Probar conexión* | `GET /api/estado` | `SilosApiService.estado()` |
| Resumen / Silos → *Actualizar* | `GET /api/silos` | `SilosApiService.obtenerSilos()` |
| Administrar silos → lista (**Read**) | `GET /api/granjas` y `GET /api/silos` | `obtenerGranjas()`, `obtenerSilos()` |
| Administrar silos → *Nuevo silo* (**Create**) | `POST /api/silos` | `SilosApiService.crearSilo()` |
| Administrar silos → *Editar* (**Update**) | `PUT /api/silos/{id}` | `SilosApiService.actualizarSilo()` |
| Administrar silos → *Eliminar* (**Delete**) | `DELETE /api/silos/{id}` | `SilosApiService.eliminarSilo()` |
| Registrar movimiento | `POST /api/silos/{id}/movimientos` | `SilosApiService.registrarMovimiento()` |

El microservicio también expone `PUT /api/alertas/{id}/atender` y `DELETE /api/alertas/{id}`, que están probados con MockMvc y quedan para integrarse en la app en la EFT.

### Flujo: Administrar silos (CRUD completo)

Pantalla solo para **supervisores** (Perfil → *Administrar silos en el servidor*):

1. **Read:** al abrir, `AdministrarSilosViewModel` pide las granjas y los silos al microservicio. `AdminSilosRepository` copia el catálogo en Room: agrega los silos nuevos, actualiza sus datos y quita los que ya no existen.
2. **Create:** el botón *Nuevo silo* abre un formulario validado (código `P-05`, granja, nombre, alimento, capacidad, nivel inicial y consumo). Hace `POST /api/silos` y, si el servidor lo acepta (201), lo guarda en Room.
3. **Update:** el lápiz abre el mismo formulario con los datos. El nivel no se edita, porque cambia solo con movimientos, y la capacidad no puede quedar bajo el alimento actual. Hace `PUT`.
4. **Delete:** el basurero pide confirmación y hace `DELETE`. En Room se borra el silo con sus movimientos, alertas e incidencias (borrado en cascada).
5. Si el servidor rechaza un cambio (por ejemplo, **409** por un código repetido o **422** por una regla), el formulario sigue abierto y muestra el mensaje del servidor. **Room no se modifica**.

Así, lo que se crea, edita o elimina aparece de inmediato en el Resumen, en Silos y en el Detalle.

### Flujo: sincronizar niveles

1. El usuario toca **Actualizar** (o desliza hacia abajo en Silos).
2. `SiloRepository.sincronizar()` pide `GET /api/silos` a través de `MonitoreoRemoto`.
3. Por cada silo, si el nivel bajó, registra en Room un movimiento **CONSUMO** ("Lectura automática del sensor") y actualiza el nivel.
4. Evalúa las reglas de alertas. Si un silo empeora, crea la alerta y envía la **notificación** local.
5. Si no hay conexión, muestra *"No se pudo conectar con el servidor (…). Se muestran los datos guardados en el teléfono"*.

### Flujo: registrar un movimiento

```
Formulario validado ─▶ POST al microservicio
                         ├─ 201 Created ─────────▶ se guarda en Room · "Sincronizado con el servidor"
                         ├─ 400 / 422 (regla) ───▶ NO se guarda · se muestra el mensaje del servidor
                         └─ sin conexión ────────▶ se guarda solo en Room · "quedó guardado en el teléfono"
```

`MonitoreoRemoto` transforma los errores: una `HttpException` pasa a ser `ServidorRechazoException` con el mensaje que envía Spring Boot (por ejemplo, *"La carga supera la capacidad libre del silo"*), y una `IOException` pasa a ser un mensaje claro con la dirección del servidor.

### Configuración (Perfil → Servidor)

- **Usar microservicio silos-service:** si se desactiva, la app vuelve a la API simulada interna.
- **Dirección del servidor:** se valida con `Validadores.validarUrlServidor` (protocolo, host, puerto y seguridad) y se guarda en DataStore con la barra final que exige Retrofit.
- **Probar conexión:** llama a `GET /api/estado` y muestra *"Conectado a silos-service 1.0.0 · 12 silos"* o el motivo del error.

---

## 6. API externa: clima por granja (Open-Meteo)

Una buena parte del alimento se pierde por **humedad** (hongos), por **lluvia** (agua que entra al silo) y por **calor**. Por eso el detalle de cada silo muestra el clima actual de su granja.

- **Servicio:** `https://api.open-meteo.com/v1/forecast` (gratis, sin clave, por HTTPS).
- **Parámetros:** `latitude`, `longitude`, `current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m`, `timezone=America/Santiago`.
- **Ubicación de las granjas** (comunas del caso): El Peumo → Melipilla, Santa Elena → San Pedro, Los Aromos → Alhué (`CalculosClima.coordenadas`).
- **Recomendaciones** (`CalculosClima.recomendacion`), en orden de prioridad:
  1. Precipitación > 0 mm: revisar que las tapas del silo estén cerradas.
  2. Humedad ≥ 80 %: riesgo de hongos; revisar sellos y ventilación.
  3. Temperatura ≥ 30 °C: el alimento se deteriora más rápido.
- **Estados de la tarjeta:** `Cargando` (indicador), `Exito` (datos y recomendación) y `Error` (mensaje y botón *Reintentar*).

---

## 7. Seguridad

| Tema | Medida |
|---|---|
| Tráfico de red | `network_security_config.xml`: HTTP sin cifrar está **prohibido**, salvo hacia `localhost`/`127.0.0.1`/`10.0.2.2` (servidor de desarrollo). La API de clima va por HTTPS. El formulario del servidor rechaza HTTP hacia otras direcciones. |
| Firma del APK | Llave en `firma/silomonitor.jks` y contraseñas en `keystore.properties`, no en el código. Se incluyen en el repositorio porque lo exige la rúbrica; en producción irían fuera de él. Ver [`FIRMA_APK.md`](FIRMA_APK.md). |
| Registros | El registro de peticiones HTTP (OkHttp) solo se activa en debug. |
| Datos locales | `allowBackup="false"`; contraseñas de usuarios con hash SHA-256. |
| Microservicios | Validación de entrada con Bean Validation (`@Valid`), reglas de negocio en el servicio y errores sin trazas internas (`ManejadorErrores`). En `usuarios-service`, las contraseñas van con **BCrypt** y las respuestas nunca incluyen la clave ni su hash. |
| Permisos | Mínimo privilegio: `INTERNET`, `CAMERA`, `VIBRATE`, `POST_NOTIFICATIONS`; la galería usa el selector del sistema y no pide permiso de almacenamiento. |

---

## 8. Pruebas y cobertura

### Cobertura (rúbrica IE 3.2.1: al menos 80 % del código lógico)

La cobertura se mide con **Kover** sobre la **lógica de la app**: los paquetes `domain` (reglas y validaciones), `viewmodel`, `repository` y `data.remote` (clientes Retrofit). La interfaz (Compose) se prueba aparte con Compose UI Test.

| Métrica | Cobertura |
|---|---|
| **Líneas** | **97,3 %** (1.377 de 1.415) |
| Instrucciones | 96,9 % |
| Ramas | 76,1 % |

```bat
gradlew koverHtmlReportDebug   :: reporte → app\build\reports\kover\htmlDebug\index.html
gradlew koverVerifyDebug       :: falla si la cobertura baja del 80 %
```

### Inventario de pruebas

| Dónde | Herramientas | Pruebas | Qué se prueba |
|---|---|---|---|
| `app/src/test` · `viewmodels/` (Login, Registro, Movimiento, Incidencia, Resumen, Silos, Alertas, Detalle, Splash, Main y Perfil) | **Kotest + MockK + kotlinx-coroutines-test** | 38 | Validación de formularios, permisos por rol, mensajes, navegación, fotos (cámara y galería simuladas) y preferencias |
| `app/src/test` · `administrar/` | **Kotest + MockK** | 13 | CRUD de silos: ViewModel (crear, editar, eliminar, validaciones y errores del servidor) y repositorio (copia en Room) |
| `app/src/test` · `repositorio/SiloRepositoryTest`, `UsuarioRepositoryTest` | **Robolectric + Room en memoria + MockK** | 24 | Movimientos, alertas que se crean y se cierran, sincronización con el microservicio (éxito, sin conexión y rechazo 422), incidencias, login y registro |
| `app/src/test` · `remoto/MonitoreoRemotoCrudTest` | **Kotest + MockK** | 6 | Cliente del microservicio: GET, POST, PUT y DELETE, errores 404/500, API simulada y clientes Retrofit |
| `app/src/test` · `CalculosSiloTest`, `ValidadoresTest` | JUnit 4 (con *vintage engine*) | 20 | Reglas del silo (estados, días restantes, consumo) y validaciones de formularios |
| `app/src/test` · `clima/ClimaRepositoryTest` | **Kotest + MockK** | 5 | Conversión del JSON de la API, coordenadas, recomendación y error sin internet |
| `app/src/test` · `clima/ClimaViewModelTest` | **Kotest + MockK + kotlinx-coroutines-test** | 5 | Estados Cargando → Éxito / Error, no repetir la consulta, reintentar |
| `app/src/test` · `remoto/MonitoreoRemotoTest` | **Kotest + MockK** | 5 | Lecturas desde `GET /api/silos`, mensajes de error 400/422, servidor apagado |
| `app/src/test` · `servidor/ServidorViewModelTest` | **Kotest + MockK + corrutinas** | 7 | Validar y guardar la URL, probar conexión con éxito o error |
| `app/src/test` · `servidor/ValidadoresServidorTest` | **Kotest** | 8 | URL del servidor (HTTP/HTTPS, puerto, barra final) y reglas de clima |
| `app/src/test` · `servidor/ValidadoresAdministrarTest` | **Kotest** | 3 | Validaciones del formulario de silos |
| `app/src/test` · `poo/ReglaMovimientoTest` *(EFT)* | **Kotest** | 7 | Herencia y polimorfismo de las reglas, y la jerarquía de excepciones |
| `app/src/test` · `remoto/UsuariosRemotoTest` *(EFT)* | **Kotest + MockK** | 6 | Cliente de usuarios-service: login, 401, registro, 409 y servidor apagado |
| `backend/usuarios-service/...` *(EFT)* | JUnit 5 + MockMvc + Mockito | 11 | Registro (201/400/409), login (200/401), listar, cambiar rol, eliminar y BCrypt |
| `app/src/androidTest` · `ui/ClimaCardTest` | **Compose UI Test** | 3 | La tarjeta muestra carga, datos con recomendación y error con *Reintentar* |
| `backend/.../SiloControllerTest` | JUnit 5 + MockMvc + H2 en memoria | 15 | CRUD de silos, movimientos, alertas, simulación y errores 400/404/409/422 |
| `backend/.../SiloServiceTest` | JUnit 5 + Mockito | 3 | Alerta crítica, stock insuficiente y umbrales |


**Total: 147 pruebas unitarias de la app (todas pasan) + 3 de interfaz + 18 de silos-service + 11 de usuarios-service (todas pasan).**

### Cómo ejecutarlas

- **Unitarias de la app:** en Android Studio, clic derecho en `app/src/test/java` → **Run 'Tests in…'**, o en la terminal `gradlew testDebugUnitTest`. Se configuró `useJUnitPlatform()` para que Kotest (JUnit 5) y las pruebas antiguas (JUnit 4) corran juntas.
- **De interfaz:** con el emulador o el celular conectado, clic derecho en `app/src/androidTest/java` → **Run 'Tests in…'**, o `gradlew connectedDebugAndroidTest`.
- **Del microservicio:** en `backend/silos-service`, ejecuta `mvnw.cmd test`.
- **GitHub Actions** ejecuta las pruebas de la app y del microservicio en cada push a `main` (`.github/workflows/compilar-apk.yml`).

### Por qué estas pruebas

- Se prueba la lógica que **no depende de la pantalla** (repositorios, ViewModels y reglas), gracias a que MVVM la separa.
- **MockK** reemplaza la red y el DataStore, así las pruebas son rápidas, no necesitan internet ni el servidor y siempre dan el mismo resultado.
- Todos los ViewModels reciben sus dependencias por el constructor (`ContenedorApp` o el repositorio), con un valor por defecto para la app real. Así, en las pruebas se reemplazan por simulacros de MockK.
- Los repositorios que usan Room se prueban con **Robolectric** y una base **en memoria real**, así se verifican también las consultas SQL y las transacciones.

---

## 9. Cómo ejecutar la demostración completa

1. **Microservicios:** doble clic en `backend/silos-service/iniciar-servidor.bat` y en `backend/usuarios-service/iniciar-servidor.bat`. Espera los dos *"Started …"* y revisa <http://localhost:8080/api/estado> y <http://localhost:8081/api/estado>.
2. **Celular por cable o emulador:** ejecuta `backend/conectar-celular.bat` (hace `adb reverse` de los puertos 8080 y 8081).
3. **App:** ▶ Run, o instala el APK firmado. Ingresa como `supervisor@silomonitor.test` / `Super1234`.
4. **Perfil → Servidor:** las direcciones son `http://localhost:8080/` y `http://localhost:8081/` → **Probar conexión** → *"Conectado a silos-service…"* y *"Conectado a usuarios-service…"*.
5. **Resumen → Actualizar:** *"Datos actualizados desde el microservicio"*.
6. **Simular un día de consumo en el servidor** (todavía sin actualizar la app): doble clic en `backend/simular-un-dia.bat`.
7. **Validación del servidor (422):** en la app, registra un **consumo** igual a todo el alimento que muestra un silo. El servidor ya tiene menos stock y lo rechaza: el formulario muestra el mensaje de Spring Boot *"La cantidad supera el alimento disponible…"*.
8. **Resumen → Actualizar:** los niveles bajan, aparecen alertas nuevas con notificación y vibración.
9. **Registrar una carga** en un silo crítico → *"Sincronizado con el servidor"*. Verifícalo en `http://localhost:8080/api/silos/<id>`.
10. **Detalle del silo → Clima en la granja:** temperatura, humedad y recomendación (API externa).
11. **Perfil → Administrar silos en el servidor (CRUD):** crea `P-05`, edítalo (cambia la capacidad), revísalo en `http://localhost:8080/api/silos/P-05` y elimínalo. Intenta crear `P-01`: el servidor responde **409** y el formulario lo muestra.
12. **Detener el microservicio** y registrar un movimiento → *"Sin conexión con el servidor: quedó guardado en el teléfono"* (modo offline).

---

## 10. Tecnologías y versiones

| App Android | Microservicio |
|---|---|
| Kotlin 2.0.21 · AGP 8.7.3 · compileSdk/targetSdk 35 · minSdk 26 | Java 17 · Spring Boot 3.3.5 · Maven Wrapper 3.9.9 |
| Jetpack Compose (BOM 2024.12.01) · Material 3 · Navigation Compose 2.8.5 | Spring Web · Spring Data JPA · Bean Validation |
| Room 2.6.1 · DataStore 1.1.1 · Coroutines 1.9.0 | H2 (guardada en archivo) |
| **Retrofit 2.11.0 · Gson · OkHttp 4.12.0** | JUnit 5 · MockMvc · Mockito · AssertJ |
| **Kotest 5.9.1 · MockK 1.13.13 · kotlinx-coroutines-test · Robolectric 4.14 · Kover 0.8.3 · Compose UI Test** | |

---

## 11. Limitaciones y próximos pasos

- Pantalla de administración de usuarios en la app (los endpoints GET, PUT y DELETE de `usuarios-service` ya existen).
- Integrar en la app `PUT /api/alertas/{id}/atender` y `DELETE /api/alertas/{id}`, para que atender una alerta también quede en el servidor.
- Reintentar automáticamente los movimientos que quedaron solo en el teléfono, en segundo plano con **WorkManager**.
- Publicar el microservicio con **HTTPS** y una base de datos MySQL/PostgreSQL en vez de H2.
