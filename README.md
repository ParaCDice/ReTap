# ReTap

untap but not :)

## Run the whole application locally

**Requirements:** Git and Docker Desktop (Windows/macOS) or Docker Engine + Compose (Linux). Start Docker before proceeding. **No local Java, Maven, MySQL, or MongoDB installation is required.**

```bash
git clone https://github.com/ParaCDice/ReTap.git
cd ReTap
```

- **Windows (PowerShell):** `powershell -NoProfile -ExecutionPolicy Bypass -File .\start.ps1`
- **Linux/macOS:** `bash start.sh`

Then open **http://localhost:8081**.

The scripts generate per-device credentials once, build both Spring Boot applications, and start all four Docker containers:

- **RetapUI:** Frontend website, running on port `8081`.
- **RetapAPI:** Backend API, running on port `8080`.
- **MySQL:** Card database and Scryfall data.
- **MongoDB:** User accounts and associated data.

On a fresh installation, the API automatically begins importing the Scryfall card catalog.

See [QUICKSTART.md](QUICKSTART.md) for additional commands, troubleshooting, and setup details.