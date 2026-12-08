
const TOKEN_KEY = "retapAccessToken";

const homeMain = document.querySelector(".home-main");
const homeMessage = document.getElementById("home-message");
const usernameDisplay = document.getElementById("welcome-username");

const logoutButton = document.getElementById("logout-button");
const createRoomButton = document.getElementById("create-room");


async function loadUser() {
    const token = sessionStorage.getItem(TOKEN_KEY);

    if (!token) {
        returnToLogin("Please log in to continue.");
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
            returnToLogin("Your login has expired. Please sign in again.");
            return;
        }

        if (response.status === 403) {
            homeMessage.textContent = "You do not have permission to access this page.";
            return;
        }

        if (!response.ok) {
            homeMessage.textContent = "Unable to load your account.";
            return;
        }

        const user = await response.json();

        usernameDisplay.textContent = user.username;

        homeMessage.textContent = "";
        homeMain.hidden = false;

    } catch (error) {
        homeMessage.textContent = "Could not contact the server.";
    }
}



function returnToLogin(message) {
    sessionStorage.removeItem(TOKEN_KEY);

    sessionStorage.setItem("retapNotice", message);

    window.location.replace("/login.html");
}

logoutButton.addEventListener("click", function() {
    returnToLogin("You have been logged out.");
});


createRoomButton.addEventListener("click", function() {
    window.location.assign("/choose-deck.html");
});

loadUser();
