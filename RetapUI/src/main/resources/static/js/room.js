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
const libraryZoneCount = document.getElementById("library-zone-count");
const libraryPile = document.getElementById("library-pile");

const cardStateByElement = new WeakMap();

const zoneElements = {
    hand: document.getElementById("zone-hand"),
    command: document.getElementById("zone-command"),
    library: document.getElementById("zone-library"),
    graveyard: document.getElementById("zone-graveyard"),
    exile: document.getElementById("zone-exile")
};

const selectedDeckId = new URLSearchParams(
    window.location.search
).get("deckId");

// ----------------------------------------
// GAME STATE
// ----------------------------------------

// The library is just data (no DOM). Its TOP card is the END of the array.
let library = [];

// Hand / graveyard / exile hold card states (DOM-backed).
// Anything not in one of these is on the battlefield (free-floating).
const zones = {
    hand: [],
    command: [],
    graveyard: [],
    exile: []
};

let topCardZ = 1;

const LABEL_HEIGHT = 24;   // space reserved at the top of a zone for its label

const LAYOUT_KEY = "retapZoneLayout";
const ZONE_MIN_W = 171;    // 145px card + room for the pile offset
const ZONE_MIN_H = 244;    // label + 202px card + room for the resize handle
const ZONE_MARGIN = 8;
const ZONE_GAP = 8;

let zoneLayout = {};       // zone name -> { x, y, w, h } as fractions of the playmat

// ----------------------------------------
// LOGIN / LOADING
// ----------------------------------------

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
    zones.hand = [];
    zones.command = [];
    zones.graveyard = [];
    zones.exile = [];
    topCardZ = 1;

    // Only remove cards - the zone row lives inside the playmat too.
    playmat.querySelectorAll(".card").forEach(el => el.remove());

    library = deck.cards.filter(
        entry => entry.section === "MAIN"
    );

    for (let i = library.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));

        [library[i], library[j]] = [library[j], library[i]];
    }

    updateLibraryCount();

    loadZoneLayout();
    applyAllZones();

    const commanders = deck.cards.filter(
        entry => entry.section === "COMMANDER"
    );

    // commanders start in the command zone
    for (const entry of commanders) {
        const state = addDeckCard(entry, 0, 0);

        state.zone = "command";
        zones.command.push(state);
    }

    layoutZone("command");

    console.log("Loaded deck:", deck.name);
    console.log("Library size:", library.length);
    console.log("Commanders:", commanders.length);
}

// ----------------------------------------
// COUNTS
// ----------------------------------------

function updateLibraryCount() {
    libraryCount.textContent = library.length;
    libraryZoneCount.textContent = library.length;

    const empty = library.length === 0;

    libraryPile.classList.toggle("empty", empty);
} // we removed button so this is necessary otherwise it'd break after a while

function updateZoneCounts() {
    for (const name of Object.keys(zones)) {
        zoneElements[name].querySelector(".zone-count").textContent =
            zones[name].length;
    }
}

// ----------------------------------------
// DRAWING
// ----------------------------------------

function drawCard() {
    if (library.length === 0) return;

    const entry = library.pop();

    const state = addDeckCard(entry, 0, 0);

    state.zone = "hand";
    zones.hand.push(state);

    layoutZone("hand");
    updateLibraryCount();
}

function addDeckCard(entry, x, y) {
    const imageUrl = window.retapApiUrl(
        `/api/images/${encodeURIComponent(entry.cardId)}/face-one-thumb`
    );

    const state = createCard(
        { name: entry.cardName },
        imageUrl,
        x,
        y,
        entry
    );

    // bigger image for the Alt-hover preview (thumb as its fallback)
    state.cardElement.dataset.previewUrl = window.retapApiUrl(
        `/api/images/${encodeURIComponent(entry.cardId)}/face-one-grid`
    );
    state.cardElement.dataset.thumbUrl = imageUrl;

    return state;
}

// ----------------------------------------
// CARDS
// ----------------------------------------

function createCard(card, thumbUrl, startX, startY, entry = null) {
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
        entry,                    // original deck entry (needed to go back to the library)
        zone: "battlefield",      // "battlefield" | "hand" | "graveyard" | "exile"
        tapped: false,
        dragging: false,
        grabX: 0,
        grabY: 0
    };

    cardStateByElement.set(cardElement, state);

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

function resetTap(card) {
    if (!card.tapped) return;

    card.tapped = false;
    card.cardElement.style.rotate = "0deg";
    card.cardElement.classList.remove("tapped");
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

// ----------------------------------------
// ZONES
// ----------------------------------------

// Zone rectangle in playmat coordinates (same space placeCard uses).
function zoneRect(name) {
    const p = playmat.getBoundingClientRect();
    const z = zoneElements[name].getBoundingClientRect();

    return {
        left: z.left - p.left - playmat.clientLeft,
        top: z.top - p.top - playmat.clientTop,
        width: z.width,
        height: z.height
    };
}

// Which zone is the CENTER of this card currently over? (null = battlefield)
function zoneAt(card) {
    const r = card.cardElement.getBoundingClientRect();

    const cx = r.left + r.width / 2;
    const cy = r.top + r.height / 2;

    for (const [name, el] of Object.entries(zoneElements)) {
        const z = el.getBoundingClientRect();

        if (cx >= z.left && cx <= z.right &&
            cy >= z.top && cy <= z.bottom) {
            return name;
        }
    }

    return null;
}

function highlightZone(name) {
    for (const [zoneName, el] of Object.entries(zoneElements)) {
        el.classList.toggle("zone-hover", zoneName === name);
    }
}

// Re-position every card that lives in a zone.
function layoutZone(name) {
    if (name === "library") return;

    const cards = zones[name];
    const z = zoneRect(name);
    const top = z.top + LABEL_HEIGHT;

    if (name === "hand") {
        const padding = 8;
        const gap = 6;
        const available = z.width - padding * 2;

        const w = cards.length ? cards[0].cardElement.offsetWidth : 0;

        // spread out when there is room, overlap when there isn't
        const step = cards.length <= 1
            ? 0
            : Math.min(w + gap, (available - w) / (cards.length - 1));

        cards.forEach((card, i) => {
            placeCard(card, z.left + padding + i * step, top);
            card.cardElement.style.zIndex = ++topCardZ;
        });

    } else {
        // graveyard / exile: a pile, newest card on top
        cards.forEach((card, i) => {
            const w = card.cardElement.offsetWidth;
            const offset = Math.min(i, 12);

            placeCard(
                card,
                z.left + (z.width - w) / 2 - 6 + offset,
                top
            );
        });
    }

    updateZoneCounts();
}

// Take a card out of whatever zone it is in and put it on the battlefield.
// Returns the zone it came from so the caller can re-layout it.
function leaveZone(card) {
    const previous = card.zone;

    if (previous in zones) {
        zones[previous] = zones[previous].filter(c => c !== card);
    }

    card.zone = "battlefield";

    return previous;
}

function dropCard(card) {
    highlightZone(null);

    const target = zoneAt(card);
    const rect = card.cardElement.getBoundingClientRect();

    const isCommander =
        card.entry && card.entry.section === "COMMANDER";

    // only commanders can go into the command zone (commanders may go
    // anywhere else, including the library) - bounce anything that
    // can't go where it was dropped back above the zones
    if ((target === "library" && !card.entry) ||
        (target === "command" && !isCommander)) {
        const previous = leaveZone(card);
        const p = playmat.getBoundingClientRect();

        placeCard(
            card,
            rect.left - p.left - playmat.clientLeft,
            zoneRect("library").top - rect.height - 10
        );

        if (previous in zones) layoutZone(previous);
        else updateZoneCounts();

        return;
    }

    // ---- dropped on the library: card goes back on top ----
    if (target === "library") {
        const previous = leaveZone(card);

        card.cardElement.remove();
        library.push(card.entry);

        updateLibraryCount();

        if (previous in zones) layoutZone(previous);
        else updateZoneCounts();

        return;
    }

    // ---- dropped on hand / graveyard / exile ----
    if (target) {
        const previous = leaveZone(card);

        resetTap(card);

        if (target === "hand") {
            // insert where it was dropped so you can reorder your hand
            const centerX = rect.left + rect.width / 2;

            let index = zones.hand.findIndex(other => {
                const r = other.cardElement.getBoundingClientRect();
                return r.left + r.width / 2 > centerX;
            });

            if (index === -1) index = zones.hand.length;

            zones.hand.splice(index, 0, card);

        } else {
            zones[target].push(card);
        }

        card.zone = target;
        card.cardElement.style.zIndex = ++topCardZ;

        layoutZone(target);

        if (previous !== target && previous in zones) {
            layoutZone(previous);
        }

        return;
    }

    // ---- dropped on the open battlefield ----
    if (card.zone !== "battlefield") {
        const previous = leaveZone(card);

        layoutZone(previous);
    }
}

// ----------------------------------------
// ADJUSTABLE ZONES (move + resize, remembered between visits)
// ----------------------------------------

function clamp(value, min, max) {
    return Math.max(min, Math.min(max, value));
}

// Layout is stored as fractions of the playmat so it survives window resizes.
function toFractions(box) {
    const W = playmat.clientWidth;
    const H = playmat.clientHeight;

    return { x: box.x / W, y: box.y / H, w: box.w / W, h: box.h / H };
}

function defaultZoneLayout() {
    const W = playmat.clientWidth;
    const H = playmat.clientHeight;

    const m = ZONE_MARGIN;
    const g = ZONE_GAP;
    const pw = ZONE_MIN_W;
    const h = ZONE_MIN_H;

    // piles line up along the bottom right: library, graveyard, exile
    const pileX = i => W - m - (3 - i) * pw - (2 - i) * g;
    const bottom = H - m - h;

    return {
        hand: toFractions({
            x: m, y: bottom, w: Math.max(pw, pileX(0) - g - m), h
        }),
        library: toFractions({ x: pileX(0), y: bottom, w: pw, h }),
        graveyard: toFractions({ x: pileX(1), y: bottom, w: pw, h }),
        exile: toFractions({ x: pileX(2), y: bottom, w: pw, h }),

        // command zone: top right
        command: toFractions({ x: W - m - pw, y: m, w: pw, h })
    };
}

function loadZoneLayout() {
    zoneLayout = defaultZoneLayout();

    try {
        const saved = JSON.parse(localStorage.getItem(LAYOUT_KEY));

        if (!saved) return;

        for (const name of Object.keys(zoneElements)) {
            const f = saved[name];

            if (f && ["x", "y", "w", "h"].every(k => Number.isFinite(f[k]))) {
                zoneLayout[name] = { x: f.x, y: f.y, w: f.w, h: f.h };
            }
        }
    } catch (error) {
        // no saved layout (or storage blocked) - defaults are fine
    }
}

function saveZoneLayout() {
    try {
        localStorage.setItem(LAYOUT_KEY, JSON.stringify(zoneLayout));
    } catch (error) {
        // ignore - layout just won't be remembered
    }
}

function applyZoneBox(name) {
    const f = zoneLayout[name];
    const el = zoneElements[name];

    const W = playmat.clientWidth;
    const H = playmat.clientHeight;

    const w = clamp(f.w * W, ZONE_MIN_W, Math.max(ZONE_MIN_W, W));
    const h = clamp(f.h * H, ZONE_MIN_H, Math.max(ZONE_MIN_H, H));

    el.style.width = `${w}px`;
    el.style.height = `${h}px`;
    el.style.left = `${clamp(f.x * W, 0, Math.max(0, W - w))}px`;
    el.style.top = `${clamp(f.y * H, 0, Math.max(0, H - h))}px`;
}

function applyAllZones() {
    for (const name of Object.keys(zoneElements)) {
        applyZoneBox(name);
    }

    for (const name of Object.keys(zones)) {
        layoutZone(name);
    }
}

function resetZoneLayout() {
    try {
        localStorage.removeItem(LAYOUT_KEY);
    } catch (error) {
        // ignore
    }

    zoneLayout = defaultZoneLayout();
    applyAllZones();
}

// Drag the zone's title bar to move it, the bottom-right corner to resize it.
function attachZoneAdjust(name) {
    const el = zoneElements[name];
    const label = el.querySelector(".zone-label");

    const handle = document.createElement("div");
    handle.className = "zone-resize";
    handle.title = "Drag to resize";
    el.appendChild(handle);

    label.title = "Drag to move";

    const begin = (mode) => (event) => {
        if (event.button !== 0) return;

        const target = event.currentTarget;

        const start = {
            x: event.clientX,
            y: event.clientY,
            left: el.offsetLeft,
            top: el.offsetTop,
            width: el.offsetWidth,
            height: el.offsetHeight
        };

        target.setPointerCapture(event.pointerId);
        event.preventDefault();

        const move = (e) => {
            const W = playmat.clientWidth;
            const H = playmat.clientHeight;

            const dx = e.clientX - start.x;
            const dy = e.clientY - start.y;

            if (mode === "move") {
                el.style.left =
                    `${clamp(start.left + dx, 0, W - start.width)}px`;
                el.style.top =
                    `${clamp(start.top + dy, 0, H - start.height)}px`;
            } else {
                el.style.width =
                    `${clamp(start.width + dx, ZONE_MIN_W, W - start.left)}px`;
                el.style.height =
                    `${clamp(start.height + dy, ZONE_MIN_H, H - start.top)}px`;
            }

            layoutZone(name);   // cards in the zone follow it
        };

        const end = () => {
            target.removeEventListener("pointermove", move);
            target.removeEventListener("pointerup", end);
            target.removeEventListener("pointercancel", end);

            zoneLayout[name] = toFractions({
                x: el.offsetLeft,
                y: el.offsetTop,
                w: el.offsetWidth,
                h: el.offsetHeight
            });

            saveZoneLayout();
        };

        target.addEventListener("pointermove", move);
        target.addEventListener("pointerup", end);
        target.addEventListener("pointercancel", end);
    };

    label.addEventListener("pointerdown", begin("move"));
    handle.addEventListener("pointerdown", begin("resize"));
}

// ----------------------------------------
// CARD PREVIEW (hold Alt while hovering a card)
// ----------------------------------------

const PREVIEW_RATIO = 63 / 88;   // card width / height

const cardPreview = document.createElement("div");
cardPreview.id = "card-preview";
cardPreview.hidden = true;

const cardPreviewImg = document.createElement("img");
cardPreviewImg.alt = "";
cardPreview.appendChild(cardPreviewImg);
document.body.appendChild(cardPreview);

// if the large image can't load, fall back to the thumbnail
cardPreviewImg.addEventListener("error", () => {
    const thumb = cardPreview.dataset.thumb;

    if (thumb && cardPreviewImg.getAttribute("src") !== thumb) {
        cardPreviewImg.src = thumb;
    }
});

let altHeld = false;
let hoveredCard = null;   // the .card element under the pointer

function hidePreview() {
    cardPreview.hidden = true;
}

function showPreview(cardEl) {
    if (!cardContextMenu.hidden || cardInspector.open) {
        hidePreview();
        return;
    }
    const url = cardEl && cardEl.isConnected && cardEl.dataset.previewUrl;

    if (!url) {
        hidePreview();
        return;
    }

    const h = Math.min(window.innerHeight * 0.85, 560);
    const w = h * PREVIEW_RATIO;

    cardPreview.style.width = `${w}px`;
    cardPreview.style.height = `${h}px`;

    if (cardPreview.dataset.url !== url) {
        cardPreview.dataset.url = url;
        cardPreview.dataset.thumb = cardEl.dataset.thumbUrl || "";
        cardPreviewImg.src = url;
    }

    // beside the card: to its right if there's room, otherwise its left
    const r = cardEl.getBoundingClientRect();
    const gap = 12;

    let left = r.right + gap;

    if (left + w > window.innerWidth - 8) left = r.left - gap - w;

    left = clamp(left, 8, Math.max(8, window.innerWidth - w - 8));

    const top = clamp(
        r.top + r.height / 2 - h / 2,
        8,
        Math.max(8, window.innerHeight - h - 8)
    );

    cardPreview.style.left = `${left}px`;
    cardPreview.style.top = `${top}px`;
    cardPreview.hidden = false;
}

document.addEventListener("keydown", (event) => {
    if (event.key !== "Alt") return;

    event.preventDefault();   // stops the browser's Alt-menu focus

    if (event.repeat) return;

    altHeld = true;

    if (hoveredCard) showPreview(hoveredCard);
});

document.addEventListener("keyup", (event) => {
    if (event.key !== "Alt") return;

    event.preventDefault();

    altHeld = false;
    hidePreview();
});

window.addEventListener("blur", () => {
    altHeld = false;
    hidePreview();
});

playmat.addEventListener("pointerover", (event) => {
    hoveredCard = event.target.closest(".card");

    if (!altHeld) return;

    if (hoveredCard) showPreview(hoveredCard);
    else hidePreview();
});

playmat.addEventListener("pointerleave", () => {
    hoveredCard = null;
    hidePreview();
});

// keep the preview next to the card while it is being dragged
playmat.addEventListener("pointermove", () => {
    if (altHeld && hoveredCard) showPreview(hoveredCard);
});


// ----------------------------------------
// CARD CONTEXT MENU
// ----------------------------------------

const cardContextMenu = document.createElement("div");
const placementSubmenu = document.createElement("div");
placementSubmenu.id = "card-placement-submenu";
placementSubmenu.hidden = true;
document.body.appendChild(placementSubmenu);
cardContextMenu.id = "card-context-menu";
cardContextMenu.hidden = true;
cardContextMenu.setAttribute("aria-label", "Card actions");
document.body.appendChild(cardContextMenu);

function closePlacementSubmenu() {
    placementSubmenu.hidden = true;
    placementSubmenu.replaceChildren();
}

function closeCardContextMenu() {
    cardContextMenu.hidden = true;
    cardContextMenu.replaceChildren();
    closePlacementSubmenu();
}

function addContextAction(label, action) {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = label;

    button.addEventListener("click", () => {
        closeCardContextMenu();
        action();
    });

    cardContextMenu.appendChild(button);
}

function showPlacementSubmenu(card, trigger) {
    closePlacementSubmenu();

    const placements = [
        ["TOP OF LIBRARY", "top"],
        ["BOTTOM OF LIBRARY", "bottom"],
        ["SHUFFLE INTO LIBRARY", "shuffle"]
    ];

    for (const [label, placement] of placements) {
        const button = document.createElement("button");
        button.type = "button";
        button.textContent = label;

        button.addEventListener("click", () => {
            closeCardContextMenu();
            putCardInLibrary(card, placement);
        });

        placementSubmenu.appendChild(button);
    }

    placementSubmenu.hidden = false;

    const anchor = trigger.getBoundingClientRect();
    const width = placementSubmenu.offsetWidth;
    const height = placementSubmenu.offsetHeight;

    const x = anchor.right + width + 8 <= window.innerWidth
        ? anchor.right
        : anchor.left - width;

    const y = Math.max(
        8,
        Math.min(anchor.top, window.innerHeight - height - 8)
    );

    placementSubmenu.style.left = `${Math.max(8, x)}px`;
    placementSubmenu.style.top = `${y}px`;
}

function addPlacementAction(card) {
    const button = document.createElement("button");

    button.type = "button";
    button.textContent = "PUT ON  ▸";
    button.dataset.submenuTrigger = "placement";
    button.setAttribute("aria-haspopup", "true");

    button.addEventListener("mouseenter", () => {
        showPlacementSubmenu(card, button);
    });

    button.addEventListener("focus", () => {
        showPlacementSubmenu(card, button);
    });

    button.addEventListener("click", () => {
        showPlacementSubmenu(card, button);
    });

    button.addEventListener("keydown", event => {
        if (event.key === "ArrowRight") {
            event.preventDefault();
            showPlacementSubmenu(card, button);
            placementSubmenu.querySelector("button")?.focus();
        }
    });

    cardContextMenu.appendChild(button);
}

cardContextMenu.addEventListener("pointerover", event => {
    const button = event.target.closest("button");

    if (button && !button.dataset.submenuTrigger) {
        closePlacementSubmenu();
    }
});


// Move a card using the existing zone state.
function moveCardFromMenu(card, target) {
    if (card.zone === target) return;

    if (target === "command" &&
        card.entry?.section !== "COMMANDER") {
        return;
    }

    if (target === "library" && !card.entry) return;

    const previous = leaveZone(card);
    resetTap(card);

    if (target === "library") {
        card.cardElement.remove();
        library.push(card.entry);
        updateLibraryCount();

    } else if (target === "battlefield") {
        card.zone = "battlefield";

        placeCard(
            card,
            (playmat.clientWidth -
                card.cardElement.offsetWidth) / 2,
            40
        );

        card.cardElement.style.zIndex = ++topCardZ;

    } else {
        card.zone = target;
        zones[target].push(card);
        layoutZone(target);
    }

    if (previous in zones) {
        layoutZone(previous);
    }

    updateZoneCounts();
}


// library helpers
function shuffleLibrary() {
    for (let i = library.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [library[i], library[j]] = [library[j], library[i]];
    }
}

function putCardInLibrary(card, placement) {
    if (!card.entry) return;

    const previous = leaveZone(card);

    resetTap(card);
    card.cardElement.remove();

    switch (placement) {
        case "top":
            library.push(card.entry);
            break;

        case "bottom":
            library.unshift(card.entry);
            break;

        case "shuffle":
            library.push(card.entry);
            shuffleLibrary();
            break;

        default:
            throw new Error(`Unknown library placement: ${placement}`);
    }

    updateLibraryCount();

    if (previous in zones) {
        layoutZone(previous);
    }

    updateZoneCounts();
}


function openCardContextMenu(card, clientX, clientY) {
    closeCardContextMenu();
    hidePreview();

    const title = document.createElement("div");
    title.className = "card-menu-title";
    title.textContent = card.entry?.cardName || "Card";

    cardContextMenu.appendChild(title);

    if (card.entry?.cardId) {
        addContextAction("INSPECT CARD", () => {
            inspectCard(card);
        });
    }

    if (card.zone === "battlefield") {
        addContextAction(
            card.tapped ? "UNTAP" : "TAP",
            () => toggleTap(card)
        );
    }

    const destinations = [
        ["hand", "MOVE TO HAND"],
        ["battlefield", "MOVE TO BATTLEFIELD"],
        ["graveyard", "MOVE TO GRAVEYARD"],
        ["exile", "MOVE TO EXILE"]
    ];

    for (const [zone, label] of destinations) {
        if (card.zone !== zone) {
            addContextAction(label, () => {
                moveCardFromMenu(card, zone);
            });
        }
    }

    if (card.entry?.section === "COMMANDER" &&
        card.zone !== "command") {
        addContextAction("RETURN TO COMMAND ZONE", () => {
            moveCardFromMenu(card, "command");
        });
    }

    if (card.entry) {
        addPlacementAction(card);
    }

    cardContextMenu.hidden = false;

    const width = cardContextMenu.offsetWidth;
    const height = cardContextMenu.offsetHeight;

    const x = Math.max(
        8,
        Math.min(clientX, window.innerWidth - width - 8)
    );

    const y = Math.max(
        8,
        Math.min(clientY, window.innerHeight - height - 8)
    );

    cardContextMenu.style.left = `${x}px`;
    cardContextMenu.style.top = `${y}px`;

    cardContextMenu.querySelector("button")?.focus({
        preventScroll: true
    });
}


playmat.addEventListener("contextmenu", event => {
    const cardElement = event.target.closest(".card");

    if (cardElement) {
        const card = cardStateByElement.get(cardElement);
        if (!card) return;

        event.preventDefault();

        const bounds = cardElement.getBoundingClientRect();

        openCardContextMenu(
            card,
            event.clientX || bounds.left + 15,
            event.clientY || bounds.top + 15
        );

        return;
    }

    if (event.target.closest("#library-pile")) {
        event.preventDefault();

        openLibraryContextMenu(
            event.clientX,
            event.clientY
        );
    }
});



function openLibraryContextMenu(x, y) {
    closeCardContextMenu();
    hidePreview();

    const title = document.createElement("div");
    title.className = "card-menu-title";
    title.textContent = `LIBRARY (${library.length})`;

    cardContextMenu.appendChild(title);

    if (library.length > 0) {
        addContextAction("DRAW CARD", drawCard);

        addContextAction("DRAW CARDS...", () => {
            const input = prompt(
                `How many cards? (1-${library.length})`,
                "7"
            );

            if (input === null) return;

            const amount = Number(input);

            if (!Number.isInteger(amount) ||
                amount < 1 ||
                amount > library.length) {
                alert("Enter a valid number of cards.");
                return;
            }

            for (let i = 0; i < amount; i++) {
                drawCard();
            }
        });

        addContextAction("SHUFFLE LIBRARY", shuffleLibrary);
    }

    cardContextMenu.hidden = false;

    const width = cardContextMenu.offsetWidth;
    const height = cardContextMenu.offsetHeight;

    cardContextMenu.style.left =
        `${Math.max(8, Math.min(x, window.innerWidth - width - 8))}px`;

    cardContextMenu.style.top =
        `${Math.max(8, Math.min(y, window.innerHeight - height - 8))}px`;
}



// Clicking outside dismisses the menu.
// WITH SUB MENU SUPPORT
document.addEventListener("pointerdown", event => {
    const insideMain = cardContextMenu.contains(event.target);
    const insideSubmenu = placementSubmenu.contains(event.target);

    if (!insideMain && !insideSubmenu) {
        closeCardContextMenu();
    }
});

// Escape, scrolling, and resizing also dismiss it.
document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
        closeCardContextMenu();
    }
});

document.addEventListener(
    "scroll",
    closeCardContextMenu,
    true
);

window.addEventListener("resize", closeCardContextMenu);


// ----------------------------------------
// CARD INSPECTOR
// ----------------------------------------

const cardInspector = document.getElementById("card-inspector");
const inspectorTitle = document.getElementById(
    "card-inspector-title"
);
const inspectorStatus = document.getElementById(
    "card-inspector-status"
);
const inspectorArt = document.getElementById(
    "card-inspector-art"
);
const inspectorDetails = document.getElementById(
    "card-inspector-details"
);

const cardInfoCache = new Map();
let inspectRequestNumber = 0;

document.getElementById("close-card-inspector")
    .addEventListener("click", () => cardInspector.close());

cardInspector.addEventListener("close", () => {
    inspectRequestNumber++;
});

async function inspectCard(card) {
    const cardId = card.entry?.cardId;
    if (!cardId) return;

    const requestNumber = ++inspectRequestNumber;

    inspectorTitle.textContent = card.entry.cardName;
    inspectorStatus.textContent = "Loading card information...";
    inspectorDetails.replaceChildren();

    inspectorArt.hidden = true;
    inspectorArt.removeAttribute("src");

    if (!cardInspector.open) {
        cardInspector.showModal();
    }

    try {
        let info = cardInfoCache.get(cardId);

        if (!info) {
            const response = await authedFetch(
                `/api/cards/${encodeURIComponent(cardId)}`
            );

            if (!response) return;

            if (!response.ok) {
                throw new Error("Card information not found.");
            }

            info = await response.json();
            cardInfoCache.set(cardId, info);
        }

        if (!cardInspector.open ||
            requestNumber !== inspectRequestNumber) {
            return;
        }

        inspectorTitle.textContent = info.name;
        inspectorStatus.textContent = "";

        const artwork = info.images?.faceOneGrid ||
                        info.images?.faceOneThumb;

        if (artwork) {
            inspectorArt.src = window.retapApiUrl(artwork);
            inspectorArt.hidden = false;
        }

        inspectorDetails.replaceChildren();

        // I LOVE MDFCS OR WHATEVER THEY'RE CALLED
        for (const face of [info.faceOne, info.faceTwo]) {
            if (!face) continue;

            const section = document.createElement("section");
            section.className = "inspector-face";

            const name = document.createElement("h3");
            name.textContent = face.name || info.name;

            const mana = document.createElement("p");
            mana.textContent = face.manaCost || "";

            const type = document.createElement("p");
            type.textContent = face.typeLine || "";

            const rules = document.createElement("p");
            rules.className = "inspector-rules";
            rules.textContent = face.oracleText || "";

            section.append(name, mana, type, rules);
            inspectorDetails.appendChild(section);
        }

        const printing = document.createElement("p");
        printing.textContent =
            `Printing: ${info.setName || "Unknown set"}`;

        inspectorDetails.appendChild(printing);

    } catch (error) {
        if (cardInspector.open &&
            requestNumber === inspectRequestNumber) {
            inspectorStatus.textContent = error.message;
        }
    }
}

inspectorArt.addEventListener("error", () => {
    inspectorArt.hidden = true;
});


// ----------------------------------------
// CARD EVENTS
// ----------------------------------------

function attachCardEvents(card) {
    const cardElement = card.cardElement;

    cardElement.addEventListener("dblclick", (event) => {
        if (event.button !== 0) return;

        // only battlefield cards can be tapped
        if (card.zone !== "battlefield") return;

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

        highlightZone(zoneAt(card));
    });

    const endDrag = (event) => {
        if (!card.dragging) return;

        card.dragging = false;

        if (event.type === "pointerup") {
            dropCard(card);
        } else {
            highlightZone(null);

            // drag was interrupted: snap back into its zone if it has one
            if (card.zone in zones) layoutZone(card.zone);
        }
    };

    cardElement.addEventListener("pointerup", endDrag);
    cardElement.addEventListener("pointercancel", endDrag);
    cardElement.addEventListener("lostpointercapture", endDrag);
}

// ----------------------------------------
// STARTUP
// ----------------------------------------

// The library pile does both jobs:
//  - click it: the top card goes to your hand
//  - drag it:  the top card comes out under the pointer; from there it
//              behaves like any other card (dropping it back on the
//              library puts it back on top)
const DRAG_THRESHOLD = 5;   // px of movement before a press counts as a drag

libraryPile.addEventListener("pointerdown", (event) => {
    if (event.button !== 0 || library.length === 0) return;

    const startX = event.clientX;
    const startY = event.clientY;

    libraryPile.setPointerCapture(event.pointerId);
    event.preventDefault();

    const cleanup = () => {
        libraryPile.removeEventListener("pointermove", move);
        libraryPile.removeEventListener("pointerup", up);
        libraryPile.removeEventListener("pointercancel", cleanup);
        libraryPile.removeEventListener("lostpointercapture", cleanup);
    };

    const move = (e) => {
        if (Math.hypot(e.clientX - startX, e.clientY - startY) < DRAG_THRESHOLD) {
            return;
        }

        cleanup();

        if (library.length === 0) return;

        const entry = library.pop();
        const card = addDeckCard(entry, 0, 0);

        updateLibraryCount();

        const pile = libraryPile.getBoundingClientRect();
        const mat = playmat.getBoundingClientRect();

        // hold the card at the same point of it that was grabbed on the pile
        card.grabX = startX - pile.left;
        card.grabY = startY - pile.top;
        card.dragging = true;

        placeCard(
            card,
            e.clientX - mat.left - playmat.clientLeft - card.grabX,
            e.clientY - mat.top - playmat.clientTop - card.grabY
        );

        // hand the pointer over to the card so it keeps following it
        card.cardElement.setPointerCapture(e.pointerId);
        card.cardElement.focus({ preventScroll: true });
    };

    const up = () => {
        cleanup();
        drawCard();   // a plain click draws to hand
    };

    libraryPile.addEventListener("pointermove", move);
    libraryPile.addEventListener("pointerup", up);
    libraryPile.addEventListener("pointercancel", cleanup);
    libraryPile.addEventListener("lostpointercapture", cleanup);
});
document.getElementById("reset-zones")
    .addEventListener("click", resetZoneLayout);

for (const name of Object.keys(zoneElements)) {
    attachZoneAdjust(name);
}

window.addEventListener("resize", () => {
    if (roomMain.hidden) return;

    applyAllZones();
});

checkRoomAccess();