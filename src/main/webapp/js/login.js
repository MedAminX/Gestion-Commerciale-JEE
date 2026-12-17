'use strict';

const loginPassword = document.getElementById('login-password');
const loginToggle = document.getElementById('login-password-toggle');

if (loginPassword && loginToggle) {
    loginToggle.hidden = false;
    loginPassword.parentElement.classList.add('has-toggle');

    loginToggle.addEventListener('click', () => {
        const showPassword = loginPassword.type === 'password';
        loginPassword.type = showPassword ? 'text' : 'password';
        loginToggle.textContent = showPassword ? 'Masquer' : 'Afficher';
        loginToggle.setAttribute('aria-pressed', String(showPassword));
    });

    // Mask the password again before normal form submission.
    loginPassword.form.addEventListener('submit', () => {
        loginPassword.type = 'password';
        loginToggle.textContent = 'Afficher';
        loginToggle.setAttribute('aria-pressed', 'false');
    });
}
