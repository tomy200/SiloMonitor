# Compilación segura y firma del APK — SiloMonitor

Actividad 3.3 · DSY1105. Este documento explica qué es un APK firmado, cómo se generó el de SiloMonitor y por qué este paso es necesario antes de instalar o publicar la app.

## 1. Conceptos

| Concepto | Qué es |
|---|---|
| **APK** | El archivo instalable de Android: contiene el código compilado, los recursos, el `AndroidManifest.xml` y la firma. |
| **Firma digital** | Un sello criptográfico hecho con la **llave privada** del desarrollador. Android verifica que el APK no fue modificado y que viene del mismo autor. **Sin firma, Android no instala el APK.** |
| **KeyStore (`.jks`)** | El archivo protegido con contraseña que guarda la llave privada y su certificado. |
| **Alias** | El nombre de la llave dentro del keystore (un keystore puede tener varias). |
| **Debug vs. release** | Con **Run ▶** Android Studio firma con una llave de prueba automática (*debug*). Para distribuir la app se compila en modo **release** y se firma con una llave propia. |

Regla clave: **las actualizaciones deben firmarse con la misma llave**. Si se pierde el keystore o su contraseña, la app ya no se puede actualizar; hay que publicar otra app nueva.

## 2. Archivos de la entrega

| Archivo | Qué es |
|---|---|
| `firma/silomonitor.jks` | KeyStore con la llave `silomonitor` (RSA 2048, válida por 25 años) |
| `keystore.properties` | Ruta del keystore, alias y contraseñas (lo lee `app/build.gradle.kts`) |
| `entrega/SiloMonitor-v2.0-firmado.apk` | APK release firmado y verificado |
| `docs/capturas/verificacion_firma_apk.png` | Captura de `keytool` y `apksigner verify` |

> **Nota académica:** la rúbrica de la Evaluación Parcial 4 pide subir al repositorio el `.jks` y su configuración, por eso están incluidos. **En un proyecto real nunca se suben** la llave ni sus contraseñas: se guardan fuera del repositorio, por ejemplo en un gestor de secretos o en variables de entorno del servidor de compilación (ver sección 7).

## 3. Crear el keystore (una sola vez)

**Opción A: desde Android Studio**

1. **Build → Generate Signed App Bundle or APK…** → **APK** → **Next**.
2. En *Key store path* haz clic en **Create new…**
3. Guarda el archivo en la carpeta **`firma/`** del proyecto con el nombre `silomonitor.jks`. En un proyecto real se guarda fuera del proyecto.
4. Completa la contraseña del keystore, el alias `silomonitor`, la contraseña de la llave, una validez de **25 años** y, en *Certificate*, tu nombre y el país `CL` → **OK**.

**Opción B: con la consola** (usa el Java de Android Studio)

```bat
"C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v ^
  -keystore firma\silomonitor.jks ^
  -alias silomonitor -keyalg RSA -keysize 2048 -validity 9125
```

## 4. Generar el APK firmado

**Opción A: asistente de Android Studio** (la que pide la guía)

1. **Build → Generate Signed App Bundle or APK… → APK → Next**.
2. Elige el keystore, escribe las contraseñas y el alias → **Next**.
3. Variante **release** → **Create**.
4. Cuando aparezca *"APK(s) generated successfully"*, haz clic en **locate**. El archivo queda en `app/release/app-release.apk`.

**Opción B: automática con Gradle** (configurada en el proyecto)

1. El proyecto ya trae **`keystore.properties`**, que apunta a `firma/silomonitor.jks`. Si creas otra llave, cambia ahí la ruta y las contraseñas.
2. Ejecuta en la terminal de Android Studio:
   ```bat
   gradlew assembleRelease
   ```
3. El APK firmado queda en `app/build/outputs/apk/release/app-release.apk`.

`app/build.gradle.kts` lee esos datos en `signingConfigs { create("release") }`, así **las contraseñas no quedan escritas en el código**. Si `keystore.properties` no existe, el proyecto igual compila, pero el release sale sin firmar.

## 5. Verificar la firma

```bat
"%LOCALAPPDATA%\Android\Sdk\build-tools\35.0.0\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
```

Debe mostrar `Signer #1 certificate DN: CN=<tu nombre>, C=CL` y la huella SHA-256 del certificado. Esa huella identifica al autor del APK.

## 6. Instalar el APK en el celular o el emulador

1. **Desinstala la versión de prueba** (la de Run ▶): tiene otra firma (debug) y Android no deja reemplazar una app por otra con una firma distinta (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
2. Copia `entrega/SiloMonitor-v2.0-firmado.apk` al celular y ábrelo. Acepta **"Instalar apps desconocidas"**. También se puede arrastrar el APK sobre la ventana del emulador.
3. Abre SiloMonitor: funciona igual que una app oficial, ya sin depender de Android Studio.

Versión generada: **versionCode 2 · versionName 2.0** (se sube en cada entrega, porque Android solo acepta actualizaciones con un `versionCode` mayor).

## 7. Seguridad del empaquetado en SiloMonitor

- **Contraseñas fuera del código:** se leen de `keystore.properties`. En la entrega están en el repositorio porque lo pide la rúbrica; en producción ese archivo se excluiría con `.gitignore`.
- **Sin registro de red en release:** `HttpLoggingInterceptor` solo registra peticiones cuando `BuildConfig.DEBUG` es verdadero.
- **Tráfico cifrado:** `network_security_config.xml` prohíbe HTTP sin cifrar, salvo hacia `localhost` y `10.0.2.2` (el microservicio de desarrollo). La API de clima se consume solo por HTTPS.
- **`allowBackup="false"`:** la base de datos y la sesión no se copian en los respaldos de Google.
- **Contraseñas de usuarios con hash SHA-256:** nunca se guardan en texto plano.

## 8. Reflexión: seguridad, trazabilidad y riesgos

- **Seguridad:** la firma garantiza que el APK que instala el operario es exactamente el que compiló el equipo. Si alguien lo modifica (por ejemplo, para robar datos), la firma deja de ser válida y Android no lo instala como actualización.
- **Trazabilidad:** el certificado y el `versionCode` permiten saber quién generó cada versión y en qué orden. Junto con los commits de GitHub, se puede rastrear qué código corresponde a cada APK entregado.
- **Riesgos si no se hace bien:**
  - **Perder el keystore o la contraseña:** no se pueden publicar actualizaciones de la misma app.
  - **Subir el keystore a GitHub:** cualquiera podría firmar una app falsa haciéndose pasar por nosotros.
  - **Distribuir el APK debug:** usa una llave de prueba conocida, no sirve para publicar y deja activas opciones de depuración.
  - **No subir el `versionCode`:** los teléfonos rechazan la actualización.
- **Buenas prácticas que aplicamos:** contraseñas fuera del código (`keystore.properties`), `versionCode` incremental, verificación con `apksigner` antes de entregar y respaldo de la llave. Por exigencia de la rúbrica, la llave va en el repositorio. En producción iría fuera de él, respaldada en un lugar seguro.

## 9. Evidencias para Trello

- Captura del asistente *Generate Signed APK* con la variante **release**.
- Captura del mensaje *"APK(s) generated successfully"*.
- Captura de `apksigner verify --print-certs`.
- Foto o captura de la app instalada desde el APK en el celular.
