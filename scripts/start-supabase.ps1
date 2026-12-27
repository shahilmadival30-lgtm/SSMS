# Starts SSMS on Windows PowerShell using your local .env file connected to Supabase
$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$EnvFile = Join-Path $Root ".env"

if (-not (Test-Path $EnvFile)) {
    Write-Host "ERROR: .env file not found at $EnvFile" -ForegroundColor Red
    Write-Host "Copy .env.example to .env and fill in your Supabase connection details." -ForegroundColor Yellow
    exit 1
}

# Load key=value pairs from .env into the current process environment
Get-Content $EnvFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $idx = $line.IndexOf("=")
        $key = $line.Substring(0, $idx).Trim()
        $val = $line.Substring($idx + 1).Trim().Trim('"').Trim("'")
        [Environment]::SetEnvironmentVariable($key, $val, "Process")
    }
}

if (-not $env:POSTGRES_PASSWORD -or $env:POSTGRES_PASSWORD -like "*YOUR_*") {
    Write-Host "ERROR: Set your real Supabase password in POSTGRES_PASSWORD inside .env first." -ForegroundColor Red
    exit 1
}

if (-not $env:DATABASE_URL -or $env:DATABASE_URL -like "*REPLACE_WITH*" -or $env:DATABASE_URL -like "*YOUR_*") {
    Write-Host "ERROR: Update DATABASE_URL inside .env with your real Supabase host first." -ForegroundColor Red
    exit 1
}

if ($env:DATABASE_URL -like "*db.*.supabase.co*") {
    Write-Host "WARNING: Direct Supabase host (db.*.supabase.co) is IPv6-only on free plans and often fails with UnknownHostException on Windows." -ForegroundColor Yellow
    Write-Host "         If it fails, use Supabase's Session Pooler host (*.pooler.supabase.com:5432) and POSTGRES_USER=postgres.<project-ref>." -ForegroundColor Yellow
}

$env:SPRING_PROFILES_ACTIVE = "supabase"

# Check required tools
foreach ($cmd in @("java", "mvn", "npm")) {
    if (-not (Get-Command $cmd -ErrorAction SilentlyContinue)) {
        Write-Host "ERROR: '$cmd' is not installed or not in PATH." -ForegroundColor Red
        exit 1
    }
}

Write-Host "==> Starting Spring Boot Backend (Supabase) on http://localhost:8080 ..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$Root\backend'; mvn spring-boot:run"

if (-not (Test-Path (Join-Path $Root "frontend\node_modules"))) {
    Write-Host "==> Installing frontend packages..." -ForegroundColor Cyan
    Push-Location (Join-Path $Root "frontend")
    npm install
    Pop-Location
}

Write-Host "==> Starting React Frontend on http://localhost:5173 ..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$Root\frontend'; npm run dev"

Write-Host ""
Write-Host "  Wait until the Backend window prints 'Started SsmsApplication' (about 15-30s)." -ForegroundColor Yellow
Write-Host "  Then open: http://localhost:5173" -ForegroundColor Green
Write-Host "  Health   : http://localhost:8080/actuator/health" -ForegroundColor Green
Write-Host ""
