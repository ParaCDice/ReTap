$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw 'Docker CLI is missing. Install and start Docker Desktop first.'
}

docker info --format '{{.ServerVersion}}' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Docker engine is not running. Start Docker Desktop first.' }

docker compose version | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose is missing. Update Docker Desktop.' }

function New-RandomBytes([int] $count) {
    $bytes = New-Object byte[] $count
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return ,$bytes
}

$envPath = Join-Path $PSScriptRoot '.env'
if (-not (Test-Path $envPath)) {
    $volumeNames = @(docker volume ls --format '{{.Name}}')
    if ($LASTEXITCODE -ne 0) { throw 'Could not inspect Docker volumes.' }
    if ($volumeNames -contains 'retapsql_retap-data') {
        throw 'Existing retapsql_retap-data volume found but .env is missing. Create .env using your EXISTING MySQL password (see QUICKSTART.md). Do not delete the volume.'
    }
    $rootPass = ([BitConverter]::ToString((New-RandomBytes 24))).Replace('-', '').ToLowerInvariant()
    $sqlPass = ([BitConverter]::ToString((New-RandomBytes 24))).Replace('-', '').ToLowerInvariant()
    $jwtSecret = [Convert]::ToBase64String((New-RandomBytes 32))
    $lines = @(
        "MYSQL_ROOT_PASSWORD=$rootPass",
        "MYSQL_PASSWORD=$sqlPass",
        "RETAP_JWT_SECRET=$jwtSecret"
    )
    [System.IO.File]::WriteAllText($envPath, ($lines -join "`n") + "`n", [System.Text.Encoding]::ASCII)
    Write-Host 'Created local RetapSQL/.env (do not commit or share it).'
} else {
    Write-Host 'Using existing .env. Credentials were NOT changed.'
}

docker compose -f compose.team.yaml config --quiet
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose validation failed. Check .env and compose.team.yaml.' }

docker compose -f compose.team.yaml up -d --build
if ($LASTEXITCODE -ne 0) { throw 'Docker startup failed. Run: docker compose logs --tail=80' }

docker compose -f compose.team.yaml ps
Write-Host ''
Write-Host 'ReTap: http://localhost:8080  (or RETAP_PORT from .env)'
Write-Host 'To watch logs: docker compose -f compose.team.yaml logs -f --tail=80 app'
Write-Host 'First launch downloads and imports the card catalog; card searches may be empty initially.'
