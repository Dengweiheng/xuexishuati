(function () {
    const form = document.getElementById('loginForm');
    const usernameInput = document.getElementById('username');
    const passwordInput = document.getElementById('password');
    const errorEl = document.getElementById('formError');
    const loginBtn = document.getElementById('loginBtn');

    function showError(message) {
        errorEl.textContent = message;
        errorEl.hidden = false;
    }

    function clearError() {
        errorEl.hidden = true;
        errorEl.textContent = '';
    }

    document.querySelectorAll('[data-fill]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            usernameInput.value = btn.getAttribute('data-fill');
            passwordInput.value = '123456';
            clearError();
        });
    });

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        clearError();
        const username = usernameInput.value.trim();
        const password = passwordInput.value;
        if (!username) {
            showError('请输入用户名');
            usernameInput.focus();
            return;
        }
        if (!password) {
            showError('请输入密码');
            passwordInput.focus();
            return;
        }
        loginBtn.disabled = true;
        loginBtn.textContent = '登录中...';
        try {
            await App.request('/api/auth/login', {
                method: 'POST',
                body: { username: username, password: password }
            });
            const params = new URLSearchParams(location.search);
            let redirect = params.get('redirect') || '/questions';
            if (!redirect.startsWith('/') || redirect.startsWith('//')) {
                redirect = '/questions';
            }
            location.href = redirect;
        } catch (err) {
            showError(err.message || '登录失败');
            loginBtn.disabled = false;
            loginBtn.textContent = '登录';
        }
    });
})();
