# SiloMonitor — Monitoreo de alimento en silos

Aplicación móvil Android (**Kotlin + Jetpack Compose + Material 3**) conectada a un **microservicio propio en Spring Boot** y a una **API externa de clima**, para que operarios, supervisores y jefaturas de una empresa avícola y ganadera controlen el alimento de sus silos, reciban alertas antes de que se vacíen y registren cargas, descargas e incidencias desde terreno.

> **DSY1105 Desarrollo de Aplicaciones Móviles · Duoc UC · Sección 003D** — Caso 3: *Monitoreo de alimento en silos*.
> Versión **2.0**: Evaluación Parcial 4 (consumo de API externa, microservicio Spring Boot, pruebas unitarias, APK firmado y documentación técnica).
>
> 📄 [Documentación técnica](docs/DOCUMENTACION_TECNICA.md) · 🧩 [Microservicio silos-service](backend/silos-service/README.md) · 🔐 [Firma del APK](docs/FIRMA_APK.md)

---

## 1. Nombre del proyecto

**SiloMonitor**: app móvil + microservicio `silos-service` para el monitoreo de alimento en silos.

## 2. Integrantes

| Nombre | Rol en el equipo | GitHub |
|---|---|---|
| Tomás González Llanos | App móvil: datos (Room, DataStore, Retrofit), reglas de negocio, validaciones, recursos nativos, pruebas unitarias y firma del APK | [@tomy200](https://github.com/tomy200) |
| Antonio Espinoza | Microservicio Spring Boot, diseño Material 3, navegación, formularios y pantalla Administrar silos | [@antonioespinoza10](https://github.com/antonioespinoza10) |

**Docente:** Fernando Sepúlveda Campos · **Sede:** Melipilla · **Equipo:** N° _(por confirmar)_
**Trello:** https://trello.com/b/Wjt5M7IE/silomonitor

---

## 3. Funcionalidades

| Módulo | Detalle |
|---|---|
| Inicio de sesión y registro | Validación por campo, contraseña con hash SHA-256, "mantener sesión" (DataStore) y registro con elección del cargo: operario, supervisor o jefatura. |
| Roles y permisos | **Operario:** registra movimientos e incidencias. **Supervisor:** además atiende alertas y **administra los silos del servidor**. **Jefatura:** solo consulta. |
| Resumen general | Indicadores animados (silos normales, en advertencia y críticos), alimento disponible, prioridad de reposición y estado por granja. Botón **Actualizar** contra el microservicio. |
| Silos por granja | 3 granjas y 12 silos, con filtros por granja y estado e indicador gráfico. Se desliza hacia abajo para sincronizar. |
| Detalle del silo | Nivel animado, días restantes, gráfico de 14 días, movimientos, incidencias y **clima actual de la granja (API externa)** con recomendaciones para el alimento. |
| Registrar movimiento | Carga, descarga o consumo con validaciones y vista previa del nivel. **Se envía al microservicio** (POST); sin conexión se guarda en el teléfono. |
| **Administrar silos (CRUD)** | El supervisor **crea, edita y elimina** silos en el microservicio desde la app (GET, POST, PUT y DELETE), con formulario validado y confirmación antes de eliminar. |
| Reportar incidencia | Tipo, prioridad, descripción y foto con **cámara o galería** (obligatoria si la prioridad es alta). |
| Alertas | Activas y atendidas, con notificación y vibración cuando un silo empeora. Se cierran solas al reponer el silo. |
| Perfil | Foto de perfil, preferencias (tema, notificaciones, vibración), **conexión con el servidor** (activar, dirección validada y "Probar conexión") y cierre de sesión. |

**Reglas de negocio:** Normal **> 30 %**, Advertencia **20 – 30 %**, Crítico **< 20 %**. Una carga no puede superar la capacidad libre, ni una descarga o consumo el alimento disponible. Toda descarga lleva motivo, y una incidencia de prioridad alta requiere foto. Las reglas se aplican en la app y también en el microservicio.

---

## 4. Endpoints utilizados

### API externa — Open-Meteo (clima por granja)

| Método | URL | Uso en la app |
|---|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m&timezone=America/Santiago` | Tarjeta **"Clima en la granja"** en el detalle de cada silo (Melipilla, San Pedro y Alhué). Se consume con Retrofit y no se mezcla con los datos locales ni con el microservicio. |

### Microservicio propio — `silos-service` (Spring Boot, puerto 8080)

| Método | Endpoint | Qué hace | Uso en la app |
|---|---|---|---|
| GET | `/api/estado` | Estado del servicio | Perfil → **Probar conexión** |
| GET | `/api/granjas` | Lista las granjas | Administrar silos (formulario) |
| GET | `/api/silos` · `?granjaId=` | Lista los silos con nivel y estado | **Actualizar** niveles y lista de Administrar silos |
| GET | `/api/silos/{id}` | Un silo | — |
| **POST** | `/api/silos` | **Crea** un silo | Administrar silos → *Nuevo silo* |
| **PUT** | `/api/silos/{id}` | **Edita** nombre, alimento, capacidad y consumo | Administrar silos → *Editar* |
| **DELETE** | `/api/silos/{id}` | **Elimina** el silo con sus movimientos y alertas | Administrar silos → *Eliminar* |
| GET | `/api/silos/{id}/movimientos` | Historial del silo | — |
| **POST** | `/api/silos/{id}/movimientos` | Registra una carga, descarga o consumo | **Registrar movimiento** |
| GET | `/api/alertas` · `?activas=true` | Lista las alertas | — |
| PUT | `/api/alertas/{id}/atender` | Atiende una alerta | — |
| DELETE | `/api/alertas/{id}` | Elimina una alerta | — |
| POST | `/api/simulacion/avanzar?horas=24` | Adelanta el consumo (demo) | `backend/simular-un-dia.bat` |
| POST | `/api/simulacion/reiniciar` | Vuelve a los datos de demostración | — |

Errores con un formato único: **400** (datos inválidos, con el error de cada campo), **404** (no existe), **409** (código repetido) y **422** (rompe una regla de negocio). La app muestra el mensaje que envía el servidor.

---

## 5. Pasos para ejecutar

### Requisitos
- **Android Studio** Ladybug o más reciente (trae el JDK 21 que usa también el microservicio).
- Un celular Android 8.0+ con **depuración USB**, o un emulador.

### a) Microservicio `silos-service`
1. Doble clic en **`backend/silos-service/iniciar-servidor.bat`**. La primera vez descarga Maven y las dependencias.
   - O desde la Terminal de Android Studio: `cd backend\silos-service` y luego `.\iniciar-servidor.bat`
   - O en IntelliJ IDEA: abrir `backend/silos-service` y ejecutar `SilosServiceApplication`.
2. Esperar `Started SilosServiceApplication` y revisar <http://localhost:8080/api/estado> → `"estado":"OK"`.
3. La base de datos **H2 queda guardada** en `backend/silos-service/data/`, así que los datos se mantienen al reiniciar. Consola: <http://localhost:8080/h2-console>.

### b) App móvil
1. Abrir la carpeta del proyecto en **Android Studio** (File → Open) y esperar la sincronización de Gradle. Si lo pide, elegir **"Use JVM 21"**.
2. Conectar el celular por cable (o abrir el emulador) y ejecutar **`backend/conectar-celular.bat`**, que hace `adb reverse tcp:8080 tcp:8080`.
3. Presionar **▶ Run 'app'** e ingresar con un usuario de prueba:

| Rol | Correo | Contraseña |
|---|---|---|
| Operario | `operario@silomonitor.test` | `Operario123` |
| Supervisor | `supervisor@silomonitor.test` | `Super1234` |
| Jefatura | `jefatura@silomonitor.test` | `Jefatura123` |

4. En **Perfil → Servidor**, la dirección es `http://localhost:8080/` → **Probar conexión**.
5. Como supervisor: **Perfil → Administrar silos en el servidor** para el CRUD.

### c) Instalar el APK firmado (sin Android Studio)
Copiar **`entrega/SiloMonitor-v2.0-firmado.apk`** al celular e instalarlo. Si antes se instaló la versión de *Run*, hay que desinstalarla primero, porque tiene otra firma.

### d) Pruebas
| Qué | Cómo | Resultado |
|---|---|---|
| Pruebas unitarias de la app | Clic derecho en `app/src/test/java` → *Run Tests*, o `gradlew testDebugUnitTest` | **128 pruebas**, todas pasan |
| Cobertura de la lógica (Kover) | `gradlew koverHtmlReportDebug` → `app/build/reports/kover/htmlDebug/index.html` · `gradlew koverVerifyDebug` exige un mínimo de 80 % | **96,8 % de líneas** |
| Pruebas de interfaz | Con el celular conectado: clic derecho en `app/src/androidTest/java` → *Run Tests* | 3 pruebas (Compose UI Test) |
| Pruebas del microservicio | `cd backend\silos-service` → `mvnw.cmd test` | **18 pruebas**, todas pasan |

Herramientas: **Kotest + MockK + kotlinx-coroutines-test** (ViewModels y repositorios), **Robolectric** (repositorios con Room real en memoria), **JUnit 4/5**, **MockMvc** y **Mockito** (microservicio). El detalle está en la [documentación técnica](docs/DOCUMENTACION_TECNICA.md#6-pruebas-y-cobertura).

---

## 6. APK firmado y llave (.jks)

| Archivo | Ubicación |
|---|---|
| APK release firmado | [`entrega/SiloMonitor-v2.0-firmado.apk`](entrega/SiloMonitor-v2.0-firmado.apk) |
| Llave (KeyStore) | [`firma/silomonitor.jks`](firma/silomonitor.jks) — alias `silomonitor`, RSA 2048, válida por 25 años |
| Configuración de la firma | [`keystore.properties`](keystore.properties) + `signingConfigs` en [`app/build.gradle.kts`](app/build.gradle.kts) |

Para regenerarlo: `gradlew assembleRelease` (firma automática con `keystore.properties`), o **Build → Generate Signed App Bundle or APK → APK → `firma/silomonitor.jks` → release**. Paso a paso, verificación y reflexión de seguridad: [`docs/FIRMA_APK.md`](docs/FIRMA_APK.md).

![Verificación de la firma del APK y del .jks](docs/capturas/verificacion_firma_apk.png)

<!-- Agrega aquí tus capturas de Android Studio: -->
<!-- ![Generate Signed APK](docs/capturas/android_studio_firma.png) -->

---

## Arquitectura

```
App Android (MVVM)
UI (Compose) ──▶ ViewModel (StateFlow) ──▶ Repository ──▶ Room · DataStore
                                                └──▶ Retrofit ──▶ silos-service (Spring Boot + H2)
                                                └──▶ Retrofit ──▶ Open-Meteo (API externa)
```

```
SiloMonitor/
├── app/                         # App Android (Kotlin + Compose)
│   └── src/main/java/com/example/silomonitor/
│       ├── data/                # Room, DataStore, Retrofit (remote/) y datos de demostración
│       ├── domain/              # Reglas y validaciones (funciones puras)
│       ├── model/               # Modelos y UiState de cada pantalla
│       ├── navigation/          # Rutas (sealed class Screen) y NavHost
│       ├── repository/          # SiloRepository, UsuarioRepository, ClimaRepository, AdminSilosRepository
│       ├── viewmodel/           # Un ViewModel por pantalla
│       └── ui/                  # Pantallas y componentes Material 3
├── backend/
│   ├── silos-service/           # Microservicio Spring Boot (controller → service → repository → H2)
│   ├── conectar-celular.bat     # adb reverse para el celular por cable
│   └── simular-un-dia.bat       # adelanta 24 h de consumo (demo de alertas)
├── firma/silomonitor.jks        # Llave de firma
├── entrega/                     # APK firmado
└── docs/                        # Documentación técnica, firma y capturas
```

**Tecnologías:** Kotlin 2.0 · Compose (BOM 2024.12) · Material 3 · Navigation Compose · StateFlow · Coroutines · Room 2.6 · DataStore · Retrofit 2.11 + Gson + OkHttp · Coil · Kotest 5.9 · MockK · Robolectric · Kover · Compose UI Test — **Microservicio:** Java 17 · Spring Boot 3.3 · Spring Data JPA · Bean Validation · H2 · JUnit 5 · MockMvc · Mockito.

## Trabajo colaborativo

- **Repositorio:** https://github.com/tomy200/SiloMonitor (público, con acceso del docente).
- **Trello:** https://trello.com/b/Wjt5M7IE/silomonitor, con las listas *Por hacer · En curso · Finalizado*. Cada tarjeta tiene un responsable y el enlace a su commit.
- **GitHub Actions** compila la app, ejecuta las pruebas de la app y del microservicio, y genera el APK en cada push a `main`.
- El plan de trabajo está en [`docs/PLAN_TRABAJO.md`](docs/PLAN_TRABAJO.md).

## Próximos pasos (EFT)

- Segundo microservicio **`usuarios-service`** para validar el login y el registro en el servidor.
- Atender y eliminar alertas desde la app contra el servidor (los endpoints ya existen).
- Reenvío automático (WorkManager) de los movimientos que quedaron sin conexión.
- Publicar el microservicio con HTTPS y una base de datos MySQL/PostgreSQL.
