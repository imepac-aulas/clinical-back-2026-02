@echo off
REM Sobe o banco e a aplicacao (precisa do Maven instalado no PATH).
cd /d "%~dp0"

call "%~dp0rodar-banco-sem-pausa.bat"
if errorlevel 1 exit /b 1

where mvn >nul 2>&1
if errorlevel 1 (
    echo [AVISO] Maven nao esta no PATH. Rode a classe ApplicationAtendimento pelo IntelliJ.
    pause
    exit /b 0
)

cd /d "%~dp0.."
call mvn -q -pl ms-atendimento -am install -DskipTests
cd /d "%~dp0"
call mvn spring-boot:run
pause
