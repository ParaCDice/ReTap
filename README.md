# ReTap

ReTap is a browser-based, single-player Magic: The Gathering tabletop sandbox. Users register, log in, import a text decklist, choose a saved deck, and interact with cards in a room. This is a sandbox, not a complete automated MTG rules engine.

## Stack

- Frontend: HTML, CSS, JavaScript served by a Spring Boot 4.1.1 Java 21 application (`RetapUI`).
- Backend: Spring Boot 4.1.1 Java 21 REST API (`RetapAPI`), Spring Security, stateless JWT authentication, BCrypt password hashes.
- Databases: MongoDB 8.0 for users and saved decks; MySQL 8.4 through Spring Data JPA for the card catalog.
- External integration: Scryfall bulk catalog import and on-demand card image caching.
- Build/runtime: Maven, Docker Compose, Docker images based on Java 21.

## Prerequisites

Install **Git** and **Docker Desktop** (Windows/macOS) or **Docker Engine + Compose v2** (Linux). Start Docker before continuing. The Linux launcher also uses OpenSSL to generate secrets. Java, Maven, MongoDB and MySQL do **not** need to be installed on your host computer.

## Clone and run (one command)

```bash
git clone https://github.com/ParaCDice/ReTap.git
cd ReTap
```

From the **repository root**, on Windows PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\start.ps1
```

On Linux/macOS:

```bash
bash start.sh
```

Open **http://localhost:8081** for the website. The backend API is **http://localhost:8080**. The scripts generate the local `.env` once, build both Spring Boot applications and start four services (`ui`, `api`, `db`, `mongo`). Initial Scryfall import can take time; card searches or deck imports may not work until the catalog finishes loading.

## Environment variables

The scripts create a gitignored file at `RetapAPI/.env`. **Never commit or publish secrets.**

| Variable in `RetapAPI/.env` | Purpose |
| --- | --- |
| `MYSQL_ROOT_PASSWORD` | Password for the MySQL administrative account |
| `MYSQL_PASSWORD` | Password for the MySQL `retap` application user |
| `RETAP_JWT_SECRET` | Base64-encoded secret used to sign JWTs |

The Compose file passes the generated values and these settings to the API:

| Runtime variable | Default Compose value |
| --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://db:3306/retap` |
| `RETAP_SQL_USERNAME` | `retap` |
| `RETAP_SQL_PASSWORD` | From `MYSQL_PASSWORD` |
| `RETAP_MONGO_URI` | `mongodb://mongo:27017/retap` |
| `RETAP_JWT_SECRET` | From `.env` |
| `APP_SCRYFALL_DATA_DIR` | `/data` |
| `APP_IMAGE_STORAGE_ROOT` | `/uploads` |
| `RETAP_PORT` | Optional host-side API port, default `8080` |

Preserve the existing `.env` when restarting a machine with an existing MySQL volume. Changing the file does **not** change MySQL users' previously initialized passwords.

## Database setup and persistence

No manual schema setup is needed for a clean Docker installation. Compose starts MySQL and MongoDB with named volumes and health checks. Spring Data MongoDB creates its indexes and JPA is configured for schema updates (`ddl-auto=update`); the API imports the Scryfall catalog on a fresh database and periodically syncs it.

Named volumes store MySQL records, MongoDB records, Scryfall downloaded data and cached images. To stop safely while retaining data:

```bash
docker compose --env-file RetapAPI/.env -f compose.team.yaml down
```

**Do not use `down -v` on a populated installation.** Back up named volumes before moving or resetting the server.

## Rebuild and logs

```bash
docker compose --env-file RetapAPI/.env -f compose.team.yaml up -d --build
docker compose --env-file RetapAPI/.env -f compose.team.yaml ps
docker compose --env-file RetapAPI/.env -f compose.team.yaml logs -f --tail=100 api
```

## Automated tests

The API includes JUnit 5 parser unit tests, Spring Boot context testing, and MongoDB integration tests. From the repository root, with `compose.test.yaml` included in this release:

```bash
docker compose --env-file RetapAPI/.env -f compose.team.yaml -f compose.test.yaml run --rm tests
```

The test service uses Docker DNS to connect to the database containers. It runs `mvn -B test` against `RetapAPI` inside a Maven Java 21 image. A first run downloads Maven dependencies. A successful run ends with `BUILD SUCCESS`; save the Surefire summary as evidence. The release-specific parser tests run entirely in memory, but the **full** test suite needs running databases.

For parser tests only, on Windows with Java 21/Maven available locally:

```powershell
cd RetapAPI
.\mvnw.cmd -Dtest=DecklistParserTest,DecklistParserReleaseTests test
```

Automated test results are not claimed as passing until the full suite has been executed and recorded. See `docs/QA_v1.0.md` for the manual test cases and evidence checklist.

## Product workflows / vertical slices

1. **Account authentication:** registration saves a user in MongoDB with a BCrypt hash; login issues a JWT; authenticated pages verify the user.
2. **Deck import and persistence:** paste a decklist with optional set/collector numbers; parse and resolve cards against MySQL; store the user's deck in MongoDB; list, select, and delete saved decks.
3. **Deck-backed sandbox:** select a saved deck before room creation; shuffle the library; draw and drag cards; move them between zones and inspect printing/rules text, using cached images.


## Notes on v1.0 scope

This is a launchable **local prototype**, not an internet-ready multiuser service or a complete MTG rules engine. Game state resets on page refresh. Rules legality, multiplayer synchronization, robust persistence, and production hardening remain future work.

For server deployment, configure DNS, TLS and a reverse proxy separately. The existing front-end API routing targets `itsamber.gay` and `api.itsamber.gay`; CORS allowed origins must be coordinated with the configured domain. Never expose database ports or credentials to the public internet.

Additional deployment commands: [QUICKSTART.md](QUICKSTART.md).
