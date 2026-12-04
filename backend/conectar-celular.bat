@echo off
REM Conecta el celular (por cable USB) o el emulador con el microservicio del PC.
REM Despues de esto, en la app la URL del servidor es http://localhost:8080/
set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
"%ADB%" reverse tcp:8080 tcp:8080
if errorlevel 1 (echo No se pudo conectar: revisa que el celular este conectado y con depuracion USB.) else (echo Listo: el celular ya puede usar http://localhost:8080/)
pause
