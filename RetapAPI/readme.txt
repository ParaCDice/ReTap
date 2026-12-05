
RETAPPPP
=============================================

>>>>>>> origin/main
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
        POST http://localhost:8080/api/cards
        JSON body:
            {
                "id": "00bbaefd-e7dc-4870-ad9c-e94e27de3860", -- HAVE TO SAY THIS IS ASSIGNED TO AN ACTUAL SCRYFALL CARD, TRY THIS WITH A FILLED DB
                -- AND IT WILL CONFLICT!
              "name": "Sol Ring",
              "layout": "normal",
              "scryfallUri": "https://scryfall.com/card/test/1/sol-ring",
              "imageStatus": "highres_scan",
              "setName": "Commander Legends",
              "faceOne": {
                "name": "Sol Ring",
                "manaCost": "{1}",
                "typeLine": "Artifact",
                "oracleText": "{T}: Add some mana :J."
              }
            }
        ------------------------------
        GET http://localhost:8080/api/images/00bbaefd-e7dc-4870-ad9c-e94e27de3860 -- gets a forest
        ------------------------------
        GET http://localhost:8080/api/cards?name=Forest -- gets all cards w/ forest in their card name.
