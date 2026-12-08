
const TOKEN_KEY = "retapAccessToken";

const importForm = document.getElementById("import-form");
const deckList = document.getElementById("deck-list");
const deckMessage = document.getElementById("deck-message");

// we're the goats !!!!1!!!

const placeholderCommanders = [
    "Auntie Ool, Cursewretch",
    "Zimone, Infinite Analyst",
    "Raffine, Scheming Seer"
];

function setRandomDeckPlaceholder() {
    const previousCommander = sessionStorage.getItem(
        "lastPlaceholderCommander"
    );

    const choices = placeholderCommanders.filter(
        name => name !== previousCommander
    );

    const randomCommander = choices[
        Math.floor(Math.random() * choices.length)
    ];

    sessionStorage.setItem(
        "lastPlaceholderCommander",
        randomCommander
    );

    document.getElementById("decklist").placeholder =
        `Commander
1 ${randomCommander}

Deck
1 Sol Ring
1 Arcane Signet
1 Command Tower`;
}

setRandomDeckPlaceholder();

function showMessage(message, success = false) {
    deckMessage.textContent = message;
    deckMessage.classList.toggle("success", success);
    deckMessage.classList.toggle("error", !success);
}

function returnToLogin() {
    sessionStorage.removeItem(TOKEN_KEY);

    sessionStorage.setItem(
        "retapNotice",
        "Please log in to manage your decks."
    );

    window.location.replace("/login.html");
}

async function deckFetch(path, options = {}) {
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!token) {
        returnToLogin();
        return null;
    }

    const response = await fetch(window.retapApiUrl(path), {
        ...options,
        headers: {
            ...options.headers,
            Authorization: `Bearer ${token}`
        },
        cache: "no-store"
    });

    if (response.status === 401) {
        returnToLogin();
        return null;
    }

    return response;
}

async function loadDecks() {
    const response = await deckFetch("/api/decks");

    if (!response) return;

    if (!response.ok) {
        throw new Error("Could not retrieve saved decks.");
    }

    const decks = await response.json();

    renderDecks(decks);
}

function renderDecks(decks) {
    deckList.replaceChildren();

    if (decks.length === 0) {
        deckList.textContent = "No saved decks yet!";
        return;
    }

    for (const deck of decks) {
        const container = document.createElement("article");
        container.className = "saved-deck";

        const title = document.createElement("h3");
        title.textContent = deck.name;

        const count = document.createElement("p");
        count.textContent = `${deck.cards.length} cards`;

        const details = document.createElement("details");

        const summary = document.createElement("summary");
        summary.textContent = "VIEW CARDLIST";

        const preview = document.createElement("pre");
        preview.textContent = deck.cards
            .map(card => `[${card.section}] ${card.cardName}`)
            .join("\n");

        details.append(summary, preview);

        const deleteButton = document.createElement("button");
        deleteButton.textContent = "DELETE DECK";
        deleteButton.className = "retro-button deck-delete";

        deleteButton.addEventListener("click", async () => {
            if (!confirm(`Delete "${deck.name}"?`)) return;

            deleteButton.disabled = true;

            try {
                const response = await deckFetch(
                    `/api/decks/${deck.id}`,
                    { method: "DELETE" }
                );

                if (!response) return;

                if (!response.ok) {
                    throw new Error("Could not delete deck.");
                }

                showMessage(`Deleted "${deck.name}".`, true);

                await loadDecks();

            } catch (error) {
                showMessage(error.message);
            } finally {
                deleteButton.disabled = false;
            }
        });

        container.append(
            title,
            count,
            details,
            deleteButton
        );

        deckList.appendChild(container);
    }
}

importForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    const name = document
        .getElementById("deck-name")
        .value.trim();

    const decklist = document
        .getElementById("decklist")
        .value;

    const button = importForm.querySelector(
        'button[type="submit"]'
    );

    button.disabled = true;

    showMessage("");

    try {
        const response = await deckFetch("/api/decks/import", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                name,
                decklist
            })
        });

        if (!response) return;

        const result = await response.json().catch(() => ({}));

        if (!response.ok) {
            if (Array.isArray(result.errors)) {
                const messages = result.errors.map(error =>
                    `Line ${error.lineNumber}: ${error.message}`
                );

                showMessage(messages.join("\n"));
            } else {
                showMessage(
                    result.detail ||
                    result.error ||
                    "Import failed."
                );
            }

            return;
        }

        showMessage(
            `Imported "${result.name}" with ${result.cards.length} cards!`,
            true
        );

        importForm.reset();

        await loadDecks();

    } catch (error) {
        showMessage(
            "Unable to contact the API: " + error.message
        );
    } finally {
        button.disabled = false;
    }
});

loadDecks().catch(error => {
    showMessage(error.message);
});
