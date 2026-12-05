
const TOKEN_KEY = "retapAccessToken";

const roomMain = document.getElementById("room-main");
const roomMessage = document.getElementById("room-message");
const usernameDisplay = document.getElementById("room-username");

const playmat = document.getElementById("playmat");
const testCard = document.getElementById("test-card");
const cardImg = testCard.querySelector(".card-art");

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
        await showRandomCard();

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

async function showRandomCard() {
    const cardRes = await authedFetch("/api/cards/random");
    if (!cardRes || !cardRes.ok) return;
    const card = await cardRes.json();

    const imgRes = await authedFetch(`/api/images/${card.id}`);
    if (!imgRes || !imgRes.ok) {
        console.warn("No images for", card.name);
        return;
    }
    const images = await imgRes.json();

    if (images.faceOneThumb) {
        cardImg.src = window.retapApiUrl(images.faceOneThumb);
    }

    cardImg.alt = card.name;
}

testCard.addEventListener("dblclick", function (event){
   if(event.button !==0) return;

    if(testCard.style.rotate !== "90deg"){
        testCard.style.rotate = "90deg";
    }else{
        testCard.style.rotate = "0deg";
    }
});

testCard.addEventListener("pointerdown", function(event) {
    if (event.button !== 0) return;

    dragging = true;

    const rect = testCard.getBoundingClientRect();

    grabX = event.clientX - rect.left;
    grabY = event.clientY - rect.top;

    testCard.setPointerCapture(event.pointerId);
});


testCard.addEventListener("pointermove", function(event) {
    if (!dragging) return;

    const rect = playmat.getBoundingClientRect();

    const maxX = Math.max(
        0,
        playmat.clientWidth - testCard.offsetWidth
    );

    const maxY = Math.max(
        0,
        playmat.clientHeight - testCard.offsetHeight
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

    testCard.style.left = `${x}px`;
    testCard.style.top = `${y}px`;
});


testCard.addEventListener("pointerup", function() {
    dragging = false;
});


testCard.addEventListener("pointercancel", function() {
    dragging = false;
});


testCard.addEventListener("lostpointercapture", function() {
    dragging = false;
});


checkRoomAccess();


