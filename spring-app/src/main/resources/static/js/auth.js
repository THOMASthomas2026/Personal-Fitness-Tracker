document.querySelectorAll("[data-toggle-password]").forEach(button => {
    button.addEventListener("click", () => {
        const input = document.getElementById(button.dataset.togglePassword);
        if (!input) return;

        const showing = input.type === "text";
        input.type = showing ? "password" : "text";
        button.textContent = showing ? "Show" : "Hide";
    });
});

document.querySelectorAll("[data-auth-placeholder]").forEach(form => {
    form.addEventListener("submit", event => {
        event.preventDefault();

        const message = form.querySelector(".form-message");
        const password = form.querySelector('[name="password"]');
        const confirm = form.querySelector('[name="confirmPassword"]');

        if (confirm && password.value !== confirm.value) {
            message.textContent = "Your passwords do not match.";
            confirm.focus();
            return;
        }

        message.textContent =
            "Authentication is not connected yet. Your details have not been sent or saved.";
    });
});

const forgot = document.getElementById("forgot-password");
if (forgot) {
    forgot.addEventListener("click", event => {
        event.preventDefault();
        alert("Password recovery will be available when authentication is implemented.");
    });
}
