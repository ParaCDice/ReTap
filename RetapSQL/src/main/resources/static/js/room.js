
const TOKEN_KEY = "retapAccessToken";

const roomMain = document.getElementById("room-main");
const roomMessage = document.getElementById("room-message");
const usernameDisplay = document.getElementById("room-username");

const playmat = document.getElementById("playmat");
const solRing = document.getElementById("sol-ring");

let dragging = false;
let grabX = 0;
let grabY = 0;


async function checkRoomAccess() {
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!token) {
        returnToLogin("Please log in to use the sandbox.");
        return;
    }

    try {
        const response = await fetch("/api/auth/me", {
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

    } catch (error) {
        roomMessage.textContent = "Could not contact the server.";
    }
}


function returnToLogin(message) {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.setItem("retapNotice", message);

    window.location.replace("/login.html");
}


solRing.addEventListener("pointerdown", function(event) {
    if (event.button !== 0) return;

    dragging = true;

    const rect = solRing.getBoundingClientRect();

    grabX = event.clientX - rect.left;
    grabY = event.clientY - rect.top;

    solRing.setPointerCapture(event.pointerId);
});


solRing.addEventListener("pointermove", function(event) {
    if (!dragging) return;

    const rect = playmat.getBoundingClientRect();

    const maxX = Math.max(
        0,
        playmat.clientWidth - solRing.offsetWidth
    );

    const maxY = Math.max(
        0,
        playmat.clientHeight - solRing.offsetHeight
    );

    const x = Math.max(
        0,
        Math.min(
            maxX,
            event.clientX - rect.left - playmat.clientLeft - grabX
        )
    );

    const y = Math.max(
        0,
        Math.min(
            maxY,
            event.clientY - rect.top - playmat.clientTop - grabY
        )
    );

    solRing.style.left = `${x}px`;
    solRing.style.top = `${y}px`;
});


solRing.addEventListener("pointerup", function() {
    dragging = false;
});


solRing.addEventListener("pointercancel", function() {
    dragging = false;
});


solRing.addEventListener("lostpointercapture", function() {
    dragging = false;
});


checkRoomAccess();
