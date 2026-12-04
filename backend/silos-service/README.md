# silos-service — Microservicio de monitoreo de silos

Microservicio **Spring Boot 3 (Java 17)** que actúa como el *sistema de monitoreo* del caso: guarda las granjas, los silos, los movimientos y las alertas, y simula los sensores de nivel. La app SiloMonitor lo consume con **Retrofit**.

## Cómo iniciarlo (Windows)

1. Doble clic en **`iniciar-servidor.bat`**. La primera vez descarga Maven y las dependencias (unos minutos).
   - Usa el Java que trae Android Studio (`C:\Program Files\Android\Android Studio\jbr`) si no tienes otro instalado.
2. Cuando la consola diga `Started SilosServiceApplication`, abre en el navegador <http://localhost:8080/api/estado>. Debe responder `"estado":"OK"`.
3. Para conectar el **celular por cable** o el **emulador**, ejecuta **`../conectar-celular.bat`** (hace `adb reverse tcp:8080 tcp:8080`). En la app, la dirección del servidor queda `http://localhost:8080/`.

También se puede iniciar desde una terminal: `mvnw.cmd spring-boot:run` (Windows) o `./mvnw spring-boot:run` (Linux/Mac).

## Arquitectura (por capas)

```
controller/   →  recibe la petición HTTP y valida el cuerpo (@Valid)
service/      →  reglas de negocio: capacidad, stock, motivo de descarga, alertas
repository/   →  Spring Data JPA (H2 guardada en archivo)
model/        →  entidades: Granja, Silo, Movimiento, Alerta
dto/          →  lo que entra y sale en JSON (records)
exception/    →  errores 400 / 404 / 422 con un formato único
config/       →  datos iniciales (3 granjas, 12 silos) y reloj
```

## Endpoints

| Método | Ruta | Qué hace | Respuestas |
|---|---|---|---|
| GET | `/api/estado` | Estado del servicio (la app lo usa en *Probar conexión*) | 200 |
| GET | `/api/granjas` | Lista las granjas | 200 |
| GET | `/api/silos` · `/api/silos?granjaId=1` | Lista los silos con nivel, porcentaje y estado | 200 |
| GET | `/api/silos/{id}` | Un silo | 200 · 404 |
| POST | `/api/silos` | Crea un silo | 201 · 400 · 404 · 409 · 422 |
| PUT | `/api/silos/{id}` | Edita nombre, tipo de alimento, capacidad y consumo diario | 200 · 400 · 404 · 422 |
| DELETE | `/api/silos/{id}` | Elimina el silo con sus movimientos y alertas | 204 · 404 |
| GET | `/api/silos/{id}/movimientos` | Historial de movimientos del silo | 200 · 404 |
| POST | `/api/silos/{id}/movimientos` | Registra carga, descarga o consumo | 201 · 400 · 404 · 422 |
| GET | `/api/alertas` · `/api/alertas?activas=true` | Lista las alertas | 200 |
| PUT | `/api/alertas/{id}/atender` | Marca una alerta como atendida | 200 · 404 · 422 |
| DELETE | `/api/alertas/{id}` | Elimina una alerta | 204 · 404 |
| POST | `/api/simulacion/avanzar?horas=24` | Adelanta el consumo (para mostrar alertas en la demo) | 200 · 422 |
| POST | `/api/simulacion/reiniciar` | Borra todo y vuelve a los 12 silos de demostración | 200 |

**Códigos de error:** `400` datos con formato inválido (incluye el error de cada campo), `404` no existe el silo o la alerta, `409` ya existe un silo con ese código, `422` el dato es válido pero rompe una regla del negocio (por ejemplo, una carga mayor que la capacidad libre).

### Ejemplos (Símbolo del sistema de Windows)

```bat
curl.exe http://localhost:8080/api/silos/P-04

curl.exe -X POST http://localhost:8080/api/silos/P-04/movimientos -H "Content-Type: application/json" -d "{\"tipo\":\"CARGA\",\"cantidadKg\":10000,\"usuario\":\"Juan Perez\"}"

curl.exe -X POST "http://localhost:8080/api/simulacion/avanzar?horas=24"
```

En PowerShell hay que escribir `curl.exe` (no `curl`). Para adelantar un día de consumo también puedes hacer doble clic en `../simular-un-dia.bat`.

## Reglas de negocio (las mismas de la app)

- Estado: **Normal > 30 %**, **Advertencia 20 % – 30 %**, **Crítico < 20 %**.
- Una carga no puede superar la capacidad libre; una descarga o consumo no puede superar el alimento disponible.
- Toda descarga debe indicar su motivo.
- Si un silo empeora de estado se crea una alerta; si vuelve a Normal, sus alertas activas se cierran.

## Simulación de sensores

`LectorSensores` descuenta el consumo de cada silo **cada minuto**. Para que se note en una demostración, 1 minuto real equivale a `silos.simulacion.horas-por-minuto` horas de consumo (por defecto 0,5). Se desactiva con `silos.simulacion.activa=false`.

## Base de datos

**H2 guardada en archivo** (`data/silosdb.mv.db`): la primera vez se carga con los mismos 12 silos de la app (mismos identificadores) y **los datos se mantienen al reiniciar el servidor**. Para volver al inicio: `POST /api/simulacion/reiniciar`, o borrar la carpeta `data/`.
Consola: <http://localhost:8080/h2-console> (JDBC URL `jdbc:h2:file:./data/silosdb;AUTO_SERVER=TRUE`, usuario `sa`, sin contraseña). Las pruebas usan una base aparte en memoria (`src/test/resources/application.properties`).

## Pruebas

```bash
mvnw.cmd test        # Windows
./mvnw test          # Linux / Mac
```

18 pruebas con **JUnit 5**: `SiloControllerTest` (15, con MockMvc contra la API real y H2 en memoria: CRUD completo de silos, movimientos, alertas, simulación y errores 400/404/409/422) y `SiloServiceTest` (3, reglas del servicio con los repositorios simulados por **Mockito**).
