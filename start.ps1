
$ErrorActionPreference = 'Stop'

Set-Location $PSScriptRoot

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw 'Docker CLI is missing. Install Docker Desktop first.'
}

docker info --format '{{.ServerVersion}}' | Out-Null

if ($LASTEXITCODE -ne 0) {
    throw 'Docker is not running. Start Docker Desktop first.'
}

docker compose version | Out-Null

if ($LASTEXITCODE -ne 0) {
    throw 'Docker Compose is missing. Update Docker Desktop.'
}

Write-Host "Docker is ready."
Write-Host ""

function New-RandomBytes([int] $count) {
    $bytes = New-Object byte[] $count
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()

    try {
        $rng.GetBytes($bytes)
    }
    finally {
        $rng.Dispose()
    }

    return ,$bytes
}



$envPath = Join-Path $PSScriptRoot 'RetapAPI\.env'

if (-not (Test-Path -LiteralPath $envPath)) {

    $volumeNames = @(docker volume ls --format '{{.Name}}')

    if ($LASTEXITCODE -ne 0) {
        throw 'Could not inspect Docker volumes.'
    }

    if ($volumeNames -contains 'retapsql_retap-data') {
        throw 'An existing MySQL database was found, but RetapAPI/.env is missing. Restore the original credentials or explicitly reset your local test data before proceeding.'
    }

    Write-Host "No environment file found."
    Write-Host "Generating new credentials..."

    $rootPass = (
        [BitConverter]::ToString((New-RandomBytes 24))
    ).Replace('-', '').ToLowerInvariant()

    $sqlPass = (
        [BitConverter]::ToString((New-RandomBytes 24))
    ).Replace('-', '').ToLowerInvariant()

    $jwtSecret = [Convert]::ToBase64String(
        (New-RandomBytes 32)
    )

    $lines = @(
        "MYSQL_ROOT_PASSWORD=$rootPass"
        "MYSQL_PASSWORD=$sqlPass"
        "RETAP_JWT_SECRET=$jwtSecret"
    )

    [System.IO.File]::WriteAllText(
        $envPath,
        ($lines -join "`n") + "`n",
        [System.Text.Encoding]::ASCII
    )

    Write-Host "Created RetapAPI/.env successfully."
    Write-Host "Do not commit this file to Git."
}
else {
    Write-Host "Existing environment file found."
    Write-Host "Preserving current database credentials."
}

Write-Host ""


Write-Host "Validating Docker Compose configuration..."

docker compose --env-file $envPath -f compose.team.yaml config --quiet

if ($LASTEXITCODE -ne 0) {
    throw 'Docker Compose validation failed. Check compose.team.yaml and RetapAPI/.env.'
}

Write-Host "Configuration validated."
Write-Host ""


Write-Host "Building and starting ReTap services..."

docker compose --env-file $envPath -f compose.team.yaml up -d --build

if ($LASTEXITCODE -ne 0) {
    throw 'Docker startup failed. Check the container logs.'
}

Write-Host ""
Write-Host "Checking running containers..."

docker compose --env-file $envPath -f compose.team.yaml ps

if ($LASTEXITCODE -ne 0) {
    throw 'Could not retrieve container status.'
}
Write-Host ""

Write-Host "ReTap UI:  http://localhost:8081"
Write-Host "ReTap API: http://localhost:8080"
Write-Host ""

Write-Host "Services:"
Write-Host "  ui    - Spring Boot frontend"
Write-Host "  api   - Spring Boot backend"
Write-Host "  db    - MySQL card database"
Write-Host "  mongo - MongoDB user accounts"
Write-Host ""

Write-Host "To view API logs:"
Write-Host 'docker compose --env-file RetapAPI/.env -f compose.team.yaml logs -f api'
Write-Host ""

Write-Host "To view UI logs:"
Write-Host 'docker compose --env-file RetapAPI/.env -f compose.team.yaml logs -f ui'
Write-Host ""

Write-Host "On a fresh installation, the API will import the Scryfall card catalog."
Write-Host "Card searches may be empty until the import finishes."
Write-Host ""
