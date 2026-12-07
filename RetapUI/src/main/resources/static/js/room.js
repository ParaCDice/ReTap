const TOKEN_KEY = "retapAccessToken";

const roomMain = document.getElementById("room-main");
const roomMessage = document.getElementById("room-message");
const usernameDisplay = document.getElementById("room-username");
const playmat = document.getElementById("playmat");

let topCardZ = 1;

async function checkRoomAccess() {
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!token) {
        returnToLogin("Please log in to use the sandbox.");
        return;
    }

    try {
        const response = await fetch(window.retapApiUrl("/api/auth/me"), {
            headers: {
                "Authorization": `Bearer ${token}`
            },
            cache: "no-store"
        });

        if (response.status === 401) {
            returnToLogin("Your login has expired.");
            return;
        }

        if (!response.ok) {
            roomMessage.textContent = "Unable to verify your account.";
            return;
        }

        const user = await response.json();

        usernameDisplay.textContent = user.username;
        roomMessage.hidden = true;
        roomMain.hidden = false;
        await addRandomCards(5);

    } catch (error) {
        roomMessage.textContent = "Could not contact the server.";
    }
}

function returnToLogin(message) {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.setItem("retapNotice", message);

    window.location.replace("/login.html");
}

async function authedFetch(url) {
    const token = sessionStorage.getItem(TOKEN_KEY);
    const response = await fetch(window.retapApiUrl(url), {
        headers: { "Authorization": `Bearer ${token}` },
        cache: "no-store"
    });
    if (response.status === 401) {
        returnToLogin("Your login has expired.");
        return null;
    }
    return response;
}

function createCard(card, thumbUrl, startX, startY) {
    const cardElement = document.createElement("button");
    cardElement.type = "button";
    cardElement.className = "card";
    cardElement.style.zIndex = ++topCardZ;

    const img = document.createElement("img");
    img.className = "card-art";
    img.src = thumbUrl;
    img.alt = card.name;
    cardElement.appendChild(img);

    playmat.appendChild(cardElement);

    const state = { cardElement, tapped: false, dragging: false, grabX: 0, grabY: 0 };

    placeCard(state, startX, startY);
    attachCardEvents(state);
    return state;
}

async function addRandomCards(amount) {
    const res = await authedFetch(`/api/cards/random?amount=${amount}`);
    if (!res || !res.ok) return;
    const data = await res.json();
    console.log("random cards response:", data);
    const cards = Array.isArray(data) ? data : [data];

    let cardCount = 0;
    for (const card of cards) {
        if (!card) continue;

        const imgRes = await authedFetch(`/api/images/${card.id}`);
        if (!imgRes || !imgRes.ok) {
            console.warn("No images for", card.name);
            continue;
        }
        const images = await imgRes.json();
        if (!images.faceOneThumb) continue;

        createCard(card, window.retapApiUrl(images.faceOneThumb),
            20 + cardCount * 160, 40);
        cardCount++;
    }
}

// happens a couple times so...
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

    const x = Math.max(0, Math.min(playmat.clientWidth - visW, visX));
    const y = Math.max(0, Math.min(playmat.clientHeight - visH, visY));

    card.cardElement.style.left = `${x - pad}px`;
    card.cardElement.style.top = `${y + pad}px`;
}

function toggleTap(card) {
    const cardX = card.cardElement.offsetLeft + card.cardElement.offsetWidth / 2;
    const cardY = card.cardElement.offsetTop + card.cardElement.offsetHeight / 2;

    card.tapped = !card.tapped;
    card.cardElement.style.rotate = card.tapped ? "90deg" : "0deg";
    card.cardElement.classList.toggle("tapped", card.tapped);

    const { visibleW, visibleH } = adjustVisuals(card);
    placeCard(card, cardX - visibleW / 2, cardY - visibleH / 2);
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

        const cardRect = cardElement.getBoundingClientRect();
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
            event.clientX - rect.left - playmat.clientLeft - card.grabX,
            event.clientY - rect.top - playmat.clientTop - card.grabY
        );
    });

    const endDrag = () => { card.dragging = false; };
    cardElement.addEventListener("pointerup", endDrag);
    cardElement.addEventListener("pointercancel", endDrag);
    cardElement.addEventListener("lostpointercapture", endDrag);
}

checkRoomAccess();
document.getElementById("add-card")
    .addEventListener("click", () => addRandomCards(1));