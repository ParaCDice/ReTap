# ReTap teammate quickstart

Do **not** start the old `compose.mongo.yaml` separately.

## NEEDED

- RUN DOCKER DESKTOP OR DOCKER ENGINE
- Git
- A computer?
- patience

## pop the cherry

From a clone of ReTap, open a terminal in the **ReTap repository root**.

**Windows PowerShell:**

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\start.ps1
```

**Linux or macOS:**

```bash
bash start.sh
```

The script creates `RetapAPI/.env` with unique random secrets if it doesn't exist, builds both Java apps inside Docker, and starts all four containers (`api`, `ui`, `db`, and `mongo`). It doesn't regenerate secrets on later runs. Don't commit your `.env` pretty pretty please.

Open **http://localhost:8081** for the ReTap website.

The API runs separately at **http://localhost:8080**.

On a fresh install, there's probably jack all until the Scryfall card catalog finishes importing. Follow the logs for now.

## Everyday commands (from ReTap root)

| Goal | Command |
| --- | --- |
| Rebuild/restart after code change | `docker compose --env-file RetapAPI/.env -f compose.team.yaml up -d --build` |
| Check status | `docker compose --env-file RetapAPI/.env -f compose.team.yaml ps` |
| View API logs | `docker compose --env-file RetapAPI/.env -f compose.team.yaml logs -f --tail=80 api` |
| View UI logs | `docker compose --env-file RetapAPI/.env -f compose.team.yaml logs -f --tail=80 ui` |
| Stop everything, preserve data | `docker compose --env-file RetapAPI/.env -f compose.team.yaml down` |
| Start again | `docker compose --env-file RetapAPI/.env -f compose.team.yaml up -d` |
| Card search check | Open `http://localhost:8080/api/cards?name=Sol%20Ring&size=1` |

these are your holy tennants, and will guide you through actually running and managing the actual platform. Please use them?

**Do not use `docker compose down -v`** unless you want to blow everything up?

## Existing installs: don't accidentally lose credentials

An existing MySQL data volume keeps the database's previous password. Editing `MYSQL_PASSWORD` does not reset it. The launcher refuses to generate a new `RetapAPI/.env` if it detects the old `retapsql_retap-data` volume without an `.env`.

If you're migrating an old installation, create `RetapAPI/.env` yourself with `MYSQL_PASSWORD` set to the **existing** `retap` MySQL account password, `MYSQL_ROOT_PASSWORD` to the existing root password, and `RETAP_JWT_SECRET` to a strong base64-encoded 32-byte secret. Keep the file local. DON'T COMMIT (looking at myself)

## Troubleshooting

- **`db` unhealthy:** double-check the existing MySQL password in `RetapAPI/.env` against the initialized database volume. Never wipe the volume as a troubleshooting shortcut. Also, just run it again to be sure. Sometimes it chuds out?
- **API or UI not responding:** check that both `api` and `ui` are running. The website lives on port `8081`, while the API lives on `8080`. Check their logs using the commands above.
- **Card images aren't loading:** make sure the Scryfall import has finished, then check the API logs for image download errors.
- **Need host database ports for IDE debugging:** the databases are internal to Docker by default. Expose their ports through a local Compose override if necessary, and configure your IDE's database connections accordingly. Avoid running an IDE server and its Docker counterpart on the same host port.
