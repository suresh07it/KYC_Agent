@echo off
echo ==========================================
echo    KYC AGENT - MORNING STARTUP SCRIPT
echo ==========================================

:: 1. Set Ollama path to E: drive
echo Configuring Ollama storage to E:\ollama_models...
setx OLLAMA_MODELS "E:\ollama_models" > nul
set OLLAMA_MODELS=E:\ollama_models

:: Disable GPU to avoid CUDA errors
set OLLAMA_HOST=127.0.0.1
set OLLAMA_ORIGINS=*
set OLLAMA_NUM_GPU=0
set CUDA_VISIBLE_DEVICES=-1
set NO_GPU=1

:: 2. Start Ollama in the background
echo Starting Ollama service (STRICT CPU MODE)...
:: Kill any existing Ollama processes (tray or service)
taskkill /F /IM ollama.exe 2>NUL
taskkill /F /IM "ollama app.exe" 2>NUL
start "" "ollama" serve

:: Wait for Ollama to be ready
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

:: 3. Start the KYC Agent
echo Starting KYC Agent (Spring Boot)...
mvn spring-boot:run -DskipTests

pause