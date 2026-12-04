@echo off
REM Inicia el microservicio silos-service en http://localhost:8080
cd /d "%~dp0"
if "%JAVA_HOME%"=="" if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
echo Iniciando silos-service en http://localhost:8080 ...
echo (la primera vez descarga Maven y las dependencias: puede tardar unos minutos)
call mvnw.cmd spring-boot:run
pause
