
const loginForm = document.getElementById("login-form");
const registerForm = document.getElementById("register-form");

const loginMessage = document.getElementById("login-message");
const registerMessage = document.getElementById("register-message");

const TOKEN_KEY = "retapAccessToken";



loginForm.addEventListener("submit", async function(event) {
    event.preventDefault();

    const email = document.getElementById("login-email").value.trim();
    const password = document.getElementById("login-password").value;

    showMessage(loginMessage, "", false);

    const button = loginForm.querySelector('button[type="submit"]');
    button.disabled = true;

    try {
        const response = await fetch(window.retapApiUrl("/api/auth/login"), {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            cache: "no-store",
            body: JSON.stringify({ email, password })
        });

        const result = await response.json().catch(() => ({}));

        if (!response.ok) {
            showMessage(
                loginMessage,
                response.status === 401
                    ? "Invalid email or password."
                    : result.detail || "Login failed.",
                false
            );
            return;
        }

        if (!result.accessToken) {
            throw new Error("Missing access token");
        }

        sessionStorage.setItem(TOKEN_KEY, result.accessToken);

        window.location.assign("/home.html");

    } catch (error) {
        showMessage(
            loginMessage,
            "Unable to complete login. Please try again.",
            false
        );
    } finally {
        button.disabled = false;
    }
});


registerForm.addEventListener("submit", async function(event) {
    event.preventDefault();

    const username = document
        .getElementById("register-username").value.trim();

    const email = document
        .getElementById("register-email").value.trim();

    const password = document
        .getElementById("register-password").value;

    const confirmPassword = document
        .getElementById("confirm-password").value;

    showMessage(registerMessage, "", false);

    if (password !== confirmPassword) {
        showMessage(registerMessage, "Passwords do not match!", false);
        return;
    }

    const button = registerForm.querySelector('button[type="submit"]');
    button.disabled = true;

    try {
        const response = await fetch(window.retapApiUrl("/api/auth/register"), {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({ username, email, password })
        });

        const result = await response.json().catch(() => ({}));

        if (!response.ok) {
            showMessage(
                registerMessage,
                result.detail || "Registration failed. Check your information.",
                false
            );
            return;
        }

        showMessage(
            registerMessage,
            "Account created! You can now log in.",
            true
        );

        registerForm.reset();

    } catch (error) {
        showMessage(
            registerMessage,
            "Could not reach the server.",
            false
        );
    } finally {
        button.disabled = false;
    }
});


function showMessage(element, message, success) {
    element.textContent = message;
    element.classList.toggle("success", success);
}

const notice = sessionStorage.getItem("retapNotice");

if (notice) {
    showMessage(loginMessage, notice, false);
    sessionStorage.removeItem("retapNotice");
}
