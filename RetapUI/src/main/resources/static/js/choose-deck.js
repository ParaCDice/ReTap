
const TOKEN_KEY = "retapAccessToken";

const deckOptions = document.getElementById("deck-options");
const chooseMessage = document.getElementById("choose-message");

function returnToLogin() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.setItem(
        "retapNotice",
        "Please log in to create a room."
    );

    window.location.replace("/login.html");
}

async function loadDeckChoices() {
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!token) {
        returnToLogin();
        return;
    }

    try {
        const response = await fetch(
            window.retapApiUrl("/api/decks"),
            {
                headers: {
                    Authorization: `Bearer ${token}`
                },
                cache: "no-store"
            }
        );

        if (response.status === 401) {
            returnToLogin();
            return;
        }

        if (!response.ok) {
            throw new Error("Could not load your saved decks.");
        }

        const decks = await response.json();

        deckOptions.replaceChildren();

        if (decks.length === 0) {
            chooseMessage.textContent =
                "You don't have any saved decks yet. Import one first!";
            return;
        }

        chooseMessage.textContent = "";

        for (const deck of decks) {
            const panel = document.createElement("article");
            panel.className = "deck-choice";

            const title = document.createElement("h3");
            title.textContent = deck.name;

            const count = document.createElement("p");
            count.textContent = `${deck.cards.length} cards`;

            const commanders = deck.cards
                .filter(card => card.section === "COMMANDER")
                .map(card => card.cardName);

            const commanderLabel = document.createElement("p");

            commanderLabel.textContent = commanders.length
                ? `Commander: ${commanders.join(", ")}`
                : "No commander specified";

            const chooseButton = document.createElement("button");

            chooseButton.type = "button";
            chooseButton.className = "retro-button";
            chooseButton.textContent = "CREATE ROOM WITH THIS DECK";

            chooseButton.addEventListener("click", () => {
                window.location.assign(
                    `/room.html?deckId=${encodeURIComponent(deck.id)}`
                );
            });

            panel.append(
                title,
                count,
                commanderLabel,
                chooseButton
            );

            deckOptions.appendChild(panel);
        }

    } catch (error) {
        chooseMessage.textContent = error.message;
    }
}

loadDeckChoices();
