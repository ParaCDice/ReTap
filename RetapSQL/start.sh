#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

command -v docker >/dev/null || { echo 'Install Docker Engine/Desktop and Compose first.' >&2; exit 1; }
docker info >/dev/null 2>&1 || { echo 'Docker is not running or your user lacks access to it.' >&2; exit 1; }
docker compose version >/dev/null || { echo 'Install Docker Compose v2.' >&2; exit 1; }

if [[ ! -f .env ]]; then
    if docker volume inspect retapsql_retap-data >/dev/null 2>&1; then
        echo 'Existing retapsql_retap-data volume found without .env.' >&2
        echo 'Create .env with the EXISTING MySQL password; see QUICKSTART.md. Do not delete the volume.' >&2
        exit 1
    fi
    command -v openssl >/dev/null || { echo 'OpenSSL is needed to generate local credentials.' >&2; exit 1; }
    umask 077
    {
        printf 'MYSQL_ROOT_PASSWORD=%s\n' "$(openssl rand -hex 24)"
        printf 'MYSQL_PASSWORD=%s\n' "$(openssl rand -hex 24)"
        printf 'RETAP_JWT_SECRET=%s\n' "$(openssl rand -base64 32 | tr -d '\n')"
    } > .env
    echo 'Created local RetapSQL/.env (do not commit or share it).'
else
    echo 'Using existing .env. Credentials were NOT changed.'
fi

docker compose -f compose.team.yaml config --quiet
docker compose -f compose.team.yaml up -d --build
docker compose -f compose.team.yaml ps
printf '\nReTap: http://localhost:8080 (or RETAP_PORT from .env)\n'
echo 'To watch logs: docker compose -f compose.team.yaml logs -f --tail=80 app'
echo 'First launch downloads and imports the card catalog; card searches may be empty initially.'
