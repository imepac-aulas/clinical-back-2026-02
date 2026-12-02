@echo off
REM Sobe o Postgres do ms-atendimento (porta 5433) pelo terminal,
REM sem depender do botao do IntelliJ (que quebra com acento no caminho).
cd /d "%~dp0"

docker --version >nul 2>&1
if errorlevel 1 (
    echo [ERRO] Docker nao encontrado. Abra o Docker Desktop e tente de novo.
    pause
    exit /b 1
)

echo Subindo o Postgres (porta 5433)...
docker compose up -d --wait
if errorlevel 1 (
    echo [ERRO] Falha ao subir o banco. Veja: docker compose logs
    pause
    exit /b 1
)

echo.
echo Banco pronto! Agora rode a classe ApplicationAtendimento no IntelliJ.
echo Swagger: http://localhost:8083/swagger-ui.html
echo.
pause
