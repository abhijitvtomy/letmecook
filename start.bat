@echo off
echo ========================================
echo    LetMeCook - AI Cooking Assistant
echo ========================================
echo.

:: Start Java Backend
echo [1/2] Starting Java Spring Boot Backend...
cd /d %~dp0backend
start "LetMeCook Java Backend" cmd /k "if exist target\letmecook-backend-1.0.0.jar (java -jar target\letmecook-backend-1.0.0.jar) else (call ""%~dp0..\ai chtabot java\mvnw.cmd"" spring-boot:run)"

:: Wait for backend to initialize
timeout /t 5 /nobreak >nul

:: Start Frontend
echo [2/2] Starting React Frontend...
cd /d %~dp0frontend
start "LetMeCook Frontend" cmd /k "npm install & npm run dev"

echo.
echo ========================================
echo   Backend:  http://localhost:8000
echo   Frontend: http://localhost:5173
echo   Health:   http://localhost:8000/health
echo ========================================
echo.
echo Both servers are starting in separate windows.
pause
