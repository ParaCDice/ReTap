set -euo pipefail


cd "$(dirname "$0")"
ROOT_DIR="$(pwd)"

ENV_FILE="$ROOT_DIR/RetapAPI/.env"
COMPOSE_FILE="$ROOT_DIR/compose.team.yaml"


if ! command -v docker >/dev/null 2>&1; then
    echo "Docker is missing. Install Docker Desktop or Docker Engine." >&2
    exit 1
fi

if ! docker info >/dev/null 2>&1; then
    echo "Docker is not running or cannot be accessed." >&2
    exit 1
fi

if ! docker compose version >/dev/null 2>&1; then
    echo "Docker Compose v2 is required." >&2
    exit 1
fi

echo "Docker is ready."
echo ""


if [[ ! -f "$ENV_FILE" ]]; then

    if docker volume inspect retapsql_retap-data >/dev/null 2>&1; then
        echo "An existing MySQL volume was found, but RetapAPI/.env is missing." >&2
        echo "Restore the original credentials or explicitly reset local test data." >&2
        exit 1
    fi

    if ! command -v openssl >/dev/null 2>&1; then
        echo "OpenSSL is required to generate credentials." >&2
        exit 1
    fi

    echo "No environment file found."
    echo "Generating new credentials..."

    umask 077

    ROOT_PASSWORD="$(openssl rand -hex 24)"
    SQL_PASSWORD="$(openssl rand -hex 24)"
    JWT_SECRET="$(openssl rand -base64 32 | tr -d '\n')"

    {
        printf 'MYSQL_ROOT_PASSWORD=%s\n' "$ROOT_PASSWORD"
        printf 'MYSQL_PASSWORD=%s\n' "$SQL_PASSWORD"
        printf 'RETAP_JWT_SECRET=%s\n' "$JWT_SECRET"
    } > "$ENV_FILE"

    echo "Created RetapAPI/.env successfully."
    echo "Do not commit this file to Git."

else
    echo "Existing environment file found."
    echo "Preserving current database credentials."
fi

echo ""


COMPOSE=(
    docker compose
    --env-file "$ENV_FILE"
    -f "$COMPOSE_FILE"
)

echo "Validating Docker Compose configuration..."

if ! "${COMPOSE[@]}" config --quiet; then
    echo "Docker Compose validation failed." >&2
    exit 1
fi

echo "Configuration validated."
echo ""


echo "Building and starting ReTap services..."

if ! "${COMPOSE[@]}" up -d --build; then
    echo "Docker startup failed. Check container logs." >&2
    exit 1
fi

echo ""
echo "Checking running containers..."

"${COMPOSE[@]}" ps

echo "statups done"

echo "ReTap UI:  http://localhost:8081"
echo "ReTap API: http://localhost:8080"
echo ""

echo "Services:"
echo "  ui    - Spring Boot frontend"
echo "  api   - Spring Boot backend"
echo "  db    - MySQL card database"
echo "  mongo - MongoDB user accounts"
echo ""

echo "To view API logs:"
echo "docker compose --env-file RetapAPI/.env -f compose.team.yaml logs -f api"
echo ""

echo "To view UI logs:"
echo "docker compose --env-file RetapAPI/.env -f compose.team.yaml logs -f ui"
echo ""

echo "On a fresh installation, the API will import the Scryfall card catalog."
echo "Card searches may be empty until the import finishes."
echo ""
