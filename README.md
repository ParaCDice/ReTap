# ReTap

untap but not :)

## Run the whole application locally

**Requirements:** Git and Docker Desktop (Windows/macOS) or Docker Engine + Compose (Linux). Start Docker before proceeding. **No local Java, Maven, MySQL, or MongoDB installation is required.**

```bash
git clone https://github.com/ParaCDice/ReTap.git
cd ReTap/RetapSQL
```

- **Windows (PowerShell):** `powershell -NoProfile -ExecutionPolicy Bypass -File .\start.ps1`
- **Linux/macOS:** `bash start.sh`

Then open **http://localhost:8080**. The scripts generate per-device credentials once and run the complete stack. See [RetapSQL/QUICKSTART.md](RetapSQL/QUICKSTART.md) for updates, troubleshooting, and IDE development.
