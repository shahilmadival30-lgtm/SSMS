@echo off
setlocal
set ROOT=%~dp0..

echo ==^> Starting Smart Student Management System...

echo 1/4 Starting PostgreSQL via Docker...
pushd "%ROOT%"
docker compose up -d postgres
popd

echo 2/4 Installing frontend dependencies (if needed)...
if not exist "%ROOT%\frontend\node_modules" (
  pushd "%ROOT%\frontend"
  call npm install
  popd
)

echo 3/4 Starting Spring Boot Backend in a new terminal window...
start "SSMS Backend (8080)" cmd /k "cd /d "%ROOT%\backend" && mvn spring-boot:run"

echo 4/4 Starting React Vite Frontend in a new terminal window...
start "SSMS Frontend (5173)" cmd /k "cd /d "%ROOT%\frontend" && npm run dev"

echo.
echo   Frontend : http://localhost:5173
echo   Backend  : http://localhost:8080/api/v1
echo   Swagger  : http://localhost:8080/swagger-ui.html
echo.
endlocal
