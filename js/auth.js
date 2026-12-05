document.querySelectorAll("[data-toggle-password]").forEach(button => {
    button.addEventListener("click", () => {
        const input = document.getElementById(button.dataset.togglePassword);
        if (!input) return;

        const showing = input.type === "text";
        input.type = showing ? "password" : "text";
        button.textContent = showing ? "Show" : "Hide";
        button.setAttribute("aria-label", showing ? "Show password" : "Hide password");
        button.setAttribute("aria-pressed", String(!showing));
    });
});

async function authRequest(path, options = {}) {
    let response;
    try {
        response = await fetch(`/api/auth${path}`, {
            ...options,
            credentials: "same-origin",
            headers: {
                Accept: "application/json",
                ...(options.body ? { "Content-Type": "application/json" } : {}),
                ...options.headers
            }
        });
    } catch {
        throw new Error("Could not reach the account service. Open Stride through the Spring Boot app or deploy its backend.");
    }

    const text = await response.text();
    let payload = null;
    if (text) {
        try {
            payload = JSON.parse(text);
        } catch {
            payload = null;
        }
    }

    if (!response.ok) {
        if (payload && typeof payload.error === "string") {
            throw new Error(payload.error);
        }
        if (response.status === 404) {
            throw new Error("The account service is not available on this site yet.");
        }
        if (response.status === 403) {
            throw new Error("The security check failed. Refresh this page and try again.");
        }
        if (response.status >= 500) {
            throw new Error("The account service encountered an error. Please try again.");
        }
        throw new Error(`Account request failed (${response.status}).`);
    }

    if (text && payload === null) {
        throw new Error("The account service returned an invalid response.");
    }
    return payload;
}

async function getCsrfToken() {
    const response = await authRequest("/csrf");
    if (!response || typeof response.token !== "string" || !response.token) {
        throw new Error("Could not start a secure account request. Refresh this page and try again.");
    }
    return response.token;
}

document.querySelectorAll("[data-auth-form]").forEach(form => {
    form.addEventListener("submit", async event => {
        event.preventDefault();

        const message = form.querySelector(".form-message");
        const submit = form.querySelector('button[type="submit"]');
        const email = form.querySelector('[name="email"]');
        const password = form.querySelector('[name="password"]');
        const registering = form.dataset.authForm === "register";
        const originalLabel = submit.textContent;
        let completed = false;

        message.textContent = "";
        message.classList.remove("success");
        form.setAttribute("aria-busy", "true");
        submit.disabled = true;
        submit.textContent = registering ? "Creating account..." : "Signing in...";

        try {
            const token = await getCsrfToken();
            await authRequest(registering ? "/register" : "/login", {
                method: "POST",
                headers: { "X-XSRF-TOKEN": token },
                body: JSON.stringify({
                    email: email.value.trim(),
                    password: password.value
                })
            });

            completed = true;
            if (registering) {
                password.value = "";
                submit.textContent = "Account created";
                message.textContent = "Account created. Sign in to continue.";
                message.classList.add("success");
            } else {
                window.location.assign("/");
            }
        } catch (error) {
            message.textContent = error instanceof Error
                ? error.message
                : "Unable to complete the account request. Please try again.";
        } finally {
            form.removeAttribute("aria-busy");
            if (!completed) {
                submit.disabled = false;
                submit.textContent = originalLabel;
            }
        }
    });
});
