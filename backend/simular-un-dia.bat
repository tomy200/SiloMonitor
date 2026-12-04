@echo off
REM Adelanta 24 horas de consumo en el microservicio (para mostrar alertas en la demo).
curl.exe -s -X POST "http://localhost:8080/api/simulacion/avanzar?horas=24"
echo.
echo Listo. En la app toca "Actualizar" para ver los nuevos niveles y alertas.
pause
