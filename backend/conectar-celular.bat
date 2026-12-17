@echo off
REM Conecta el celular (por cable USB) o el emulador con los microservicios del PC.
REM Despues de esto, en la app: silos-service = http://localhost:8080/  y  usuarios-service = http://localhost:8081/
set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
"%ADB%" reverse tcp:8080 tcp:8080
"%ADB%" reverse tcp:8081 tcp:8081
if errorlevel 1 (echo No se pudo conectar: revisa que el celular este conectado y con depuracion USB.) else (echo Listo: el celular ya puede usar los puertos 8080 y 8081.)
pause
