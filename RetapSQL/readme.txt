RETAPPPP
=============================================

RUN
  Open THIS folder in VS Code (File > Open Folder), not a folder above it: the run task and
  debug settings live in this folder's .vscode/, and the other examples have the same class names.
  Everything in Docker:   docker compose up --build
  Or the database in Docker and the API in VS Code (easier to debug):
    docker compose up -d db
    Ctrl+Shift+B > "Run Spring Boot"
  Stop: docker compose down     (add -v to wipe the database)
  Note: the startup test (mvnw test) needs the database running.

TRY IT:
   BASIC REQUESTS:

   