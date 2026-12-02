@echo off
cd /d "%~dp0"
docker compose up -d --wait
if errorlevel 1 (
    echo [ERRO] Falha ao subir o banco. O Docker Desktop esta aberto?
    exit /b 1
)
echo Banco pronto na porta 5433.
