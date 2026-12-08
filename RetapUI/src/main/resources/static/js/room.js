
const TOKEN_KEY = "retapAccessToken";

// ----------------------------------------
// PAGE ELEMENTS
// ----------------------------------------

const roomMain = document.getElementById("room-main");
const roomMessage = document.getElementById("room-message");
const usernameDisplay = document.getElementById("room-username");
const playmat = document.getElementById("playmat");

const deckNameDisplay = document.getElementById("room-deck-name");
const libraryCount = document.getElementById("library-count");
const addCardButton = document.getElementById("add-card");

const selectedDeckId = new URLSearchParams(
    window.location.search
).get("deckId");

let library = [];
let drawnCount = 0;
let topCardZ = 1;

function returnToLogin(message) {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.setItem("retapNotice", message);

    window.location.replace("/login.html");
}

async function authedFetch(path) {
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!token) {
        returnToLogin("Please log in to use the sandbox.");
        return null;
    }

    const response = await fetch(window.retapApiUrl(path), {
        headers: {
            Authorization: `Bearer ${token}`
        },
        cache: "no-store"
    });

    if (response.status === 401) {
        returnToLogin("Your login has expired.");
        return null;
    }

    return response;
}

async function checkRoomAccess() {
    roomMain.hidden = true;

    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!token) {
        returnToLogin("Please log in to use the sandbox.");
        return;
    }

    try {
        const response = await authedFetch("/api/auth/me");

        if (!response) return;

        if (!response.ok) {
            roomMessage.textContent =
                "Unable to verify your account.";
            return;
        }

        const user = await response.json();
        usernameDisplay.textContent = user.username;

        if (!selectedDeckId) {
            roomMessage.textContent =
                "You must choose a deck before entering a room.";
            return;
        }

        roomMessage.textContent = "Loading your deck...";

        const deckResponse = await authedFetch(
            `/api/decks/${encodeURIComponent(selectedDeckId)}`
        );

        if (!deckResponse) return;

        if (!deckResponse.ok) {
            roomMessage.textContent =
                "Could not load that deck. Please return to deck selection.";
            return;
        }

        const deck = await deckResponse.json();

        if (!Array.isArray(deck.cards) || deck.cards.length === 0) {
            roomMessage.textContent =
                "Your selected deck is empty.";
            return;
        }

        roomMain.hidden = false;

        initializeDeck(deck);

        roomMessage.hidden = true;

    } catch (error) {
        console.error("Room loading failed:", error);

        roomMessage.hidden = false;
        roomMessage.textContent =
            "Could not contact the server.";
    }
}

function initializeDeck(deck) {
    deckNameDisplay.textContent = deck.name;

    library = [];
    drawnCount = 0;
    topCardZ = 1;

    playmat.replaceChildren();

    library = deck.cards.filter(
        entry => entry.section === "MAIN"
    );

    for (let i = library.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));

        [library[i], library[j]] = [library[j], library[i]];
    }

    updateLibraryCount();

    const commanders = deck.cards.filter(
        entry => entry.section === "COMMANDER"
    );

    for (let i = 0; i < commanders.length; i++) {
        addDeckCard(
            commanders[i],
            Math.max(20, playmat.clientWidth - 170),
            20 + i * 40
        );
    }

    console.log("Loaded deck:", deck.name);
    console.log("Library size:", library.length);
    console.log("Commanders:", commanders.length);
}

function updateLibraryCount() {
    libraryCount.textContent = library.length;

    addCardButton.disabled = library.length === 0;

    addCardButton.textContent = library.length === 0
        ? "LIBRARY EMPTY"
        : "DRAW CARD";
}

function drawCard() {
    if (library.length === 0) return;

    const entry = library.pop();

    const x = 20 + (drawnCount % 4) * 160;
    const y = 40 + Math.floor(drawnCount / 4) * 45;

    addDeckCard(entry, x, y);

    drawnCount++;

    updateLibraryCount();
}

function addDeckCard(entry, x, y) {
    const imageUrl = window.retapApiUrl(
        `/api/images/${encodeURIComponent(entry.cardId)}/face-one-thumb`
    );

    return createCard(
        { name: entry.cardName },
        imageUrl,
        x,
        y
    );
}

function createCard(card, thumbUrl, startX, startY) {
    const cardElement = document.createElement("button");

    cardElement.type = "button";
    cardElement.className = "card";
    cardElement.style.zIndex = ++topCardZ;

    if (thumbUrl) {
        const img = document.createElement("img");

        img.className = "card-art";
        img.src = thumbUrl;
        img.alt = card.name;

        img.onerror = () => {
            img.remove();

            cardElement.classList.add("card-fallback");
            cardElement.textContent = card.name;
        };

        cardElement.appendChild(img);

    } else {
        cardElement.classList.add("card-fallback");
        cardElement.textContent = card.name;
    }

    playmat.appendChild(cardElement);

    const state = {
        cardElement,
        tapped: false,
        dragging: false,
        grabX: 0,
        grabY: 0
    };

    placeCard(state, startX, startY);
    attachCardEvents(state);

    return state;
}

function adjustVisuals(card) {
    const w = card.cardElement.offsetWidth;
    const h = card.cardElement.offsetHeight;

    const pad = card.tapped ? (w - h) / 2 : 0;

    return {
        visW: card.tapped ? h : w,
        visH: card.tapped ? w : h,
        pad
    };
}

function placeCard(card, visX, visY) {
    const { visW, visH, pad } = adjustVisuals(card);

    const x = Math.max(
        0,
        Math.min(playmat.clientWidth - visW, visX)
    );

    const y = Math.max(
        0,
        Math.min(playmat.clientHeight - visH, visY)
    );

    card.cardElement.style.left = `${x - pad}px`;
    card.cardElement.style.top = `${y + pad}px`;
}

function toggleTap(card) {
    const cardX =
        card.cardElement.offsetLeft +
        card.cardElement.offsetWidth / 2;

    const cardY =
        card.cardElement.offsetTop +
        card.cardElement.offsetHeight / 2;

    card.tapped = !card.tapped;

    card.cardElement.style.rotate =
        card.tapped ? "90deg" : "0deg";

    card.cardElement.classList.toggle(
        "tapped",
        card.tapped
    );

    const { visW, visH } = adjustVisuals(card);

    placeCard(
        card,
        cardX - visW / 2,
        cardY - visH / 2
    );
}


function attachCardEvents(card) {
    const cardElement = card.cardElement;

    cardElement.addEventListener("dblclick", (event) => {
        if (event.button !== 0) return;

        toggleTap(card);
    });

    cardElement.addEventListener("pointerdown", (event) => {
        if (event.button !== 0) return;

        card.dragging = true;

        const cardRect =
            cardElement.getBoundingClientRect();

        card.grabX = event.clientX - cardRect.left;
        card.grabY = event.clientY - cardRect.top;

        if (Number(cardElement.style.zIndex) !== topCardZ) {
            cardElement.style.zIndex = ++topCardZ;
        }

        cardElement.setPointerCapture(event.pointerId);
        cardElement.focus({ preventScroll: true });

        event.preventDefault();
    });

    cardElement.addEventListener("pointermove", (event) => {
        if (!card.dragging) return;

        const rect = playmat.getBoundingClientRect();

        placeCard(
            card,
            event.clientX -
                rect.left -
                playmat.clientLeft -
                card.grabX,
            event.clientY -
                rect.top -
                playmat.clientTop -
                card.grabY
        );
    });

    const endDrag = () => {
        card.dragging = false;
    };

    cardElement.addEventListener("pointerup", endDrag);
    cardElement.addEventListener("pointercancel", endDrag);
    cardElement.addEventListener("lostpointercapture", endDrag);
}

addCardButton.addEventListener("click", drawCard);

checkRoomAccess();
