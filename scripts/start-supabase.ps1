# Starts SSMS on Windows PowerShell using your local .env file connected to Supabase
$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$EnvFile = Join-Path $Root ".env"

if (-not (Test-Path $EnvFile)) {
    Write-Host "ERROR: .env file not found at $EnvFile" -ForegroundColor Red
    Write-Host "Run: Copy-Item .env.example .env  and fill in your Supabase DATABASE_URL, POSTGRES_USER, and POSTGRES_PASSWORD." -ForegroundColor Yellow
    exit 1
}

# Load key=value pairs from .env into the current session
Get-Content $EnvFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $idx = $line.IndexOf("=")
        $key = $line.Substring(0, $idx).Trim()
        $val = $line.Substring($idx + 1).Trim().Trim('"').Trim("'")
        [Environment]::SetEnvironmentVariable($key, $val, "Process")
    }
}

if (-not $env:DATABASE_URL -or $env:DATABASE_URL -like "*localhost*" -or $env:DATABASE_URL -like "*YOUR_*") {
    Write-Host "WARNING: DATABASE_URL still looks like a local/placeholder URL: $env:DATABASE_URL" -ForegroundColor Yellow
    Write-Host "Update DATABASE_URL, POSTGRES_USER, and POSTGRES_PASSWORD in .env with your Supabase Session Pooler credentials." -ForegroundColor Yellow
}

$env:SPRING_PROFILES_ACTIVE = "supabase"

Write-Host "==> Starting Spring Boot Backend (Supabase profile) on http://localhost:8080 ..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$Root\backend'; mvn spring-boot:run"

if (-not (Test-Path (Join-Path $Root "frontend\node_modules"))) {
    Write-Host "==> Installing frontend npm packages..." -ForegroundColor Cyan
    Push-Location (Join-Path $Root "frontend")
    npm install
    Pop-Location
}

Write-Host "==> Starting React Vite Frontend on http://localhost:5173 ..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$Root\frontend'; npm run dev"

Write-Host ""
Write-Host "  Frontend : http://localhost:5173" -ForegroundColor Green
Write-Host "  Backend  : http://localhost:8080/api/v1" -ForegroundColor Green
Write-Host "  Swagger  : http://localhost:8080/swagger-ui.html" -ForegroundColor Green
Write-Host ""
