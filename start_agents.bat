@echo off
setlocal

echo ==========================================
echo    KYC + TRANSACTION MONITOR - STARTUP
echo ==========================================

for %%I in ("%~dp0.") do set "ROOT_DIR=%%~fI"

:: Shared H2 DB path (one file used by both services)
set "KYC_SHARED_DB_PATH=%ROOT_DIR%\kyc_shared_db"
set "KYC_SHARED_DB_PATH_PS=%KYC_SHARED_DB_PATH:\=\\%"

:: Ollama model storage on E: (optional)
echo Configuring Ollama storage to E:\ollama_models...
set OLLAMA_MODELS=E:\ollama_models

:: Strict CPU mode (avoid CUDA/GPU crashes)
set OLLAMA_HOST=127.0.0.1
set OLLAMA_ORIGINS=*
set OLLAMA_NUM_GPU=0
set CUDA_VISIBLE_DEVICES=-1
set NO_GPU=1

echo Starting Ollama service (STRICT CPU MODE)...
taskkill /F /IM ollama.exe 2>NUL
taskkill /F /IM "ollama app.exe" 2>NUL
start "Ollama" powershell -NoExit -Command "$env:OLLAMA_HOST='127.0.0.1'; $env:OLLAMA_ORIGINS='*'; $env:OLLAMA_NUM_GPU='0'; $env:CUDA_VISIBLE_DEVICES='-1'; $env:NO_GPU='1'; $env:OLLAMA_MODELS='E:\ollama_models'; ollama serve"

echo Waiting for Ollama to respond...
:WAIT_OLLAMA
curl -s http://127.0.0.1:11434/api/tags > nul
if %errorlevel% neq 0 (
    timeout /t 2 /nobreak > nul
    goto WAIT_OLLAMA
)
echo Ollama is responsive. Waiting 5 more seconds for model runner initialization...
timeout /t 5 /nobreak > nul
echo Ollama is ready!

echo Starting KYC Agent on port 8081...
start "KYC Agent" powershell -NoExit -Command "cd '%ROOT_DIR%\KYC-agent'; $env:KYC_SHARED_DB_PATH='%KYC_SHARED_DB_PATH_PS%'; mvn spring-boot:run -DskipTests"

echo Starting Transaction Monitor Agent on port 8082...
start "Transaction Monitor Agent" powershell -NoExit -Command "cd '%ROOT_DIR%\Transaction-monitor-agent'; $env:KYC_SHARED_DB_PATH='%KYC_SHARED_DB_PATH_PS%'; mvn spring-boot:run -DskipTests"

echo ------------------------------------------
echo Started:
echo - Ollama: http://127.0.0.1:11434
echo - KYC Agent: http://localhost:8081
echo - TX Monitor Agent: http://localhost:8082
echo Shared DB file:
echo - %KYC_SHARED_DB_PATH%
echo ------------------------------------------

pause

