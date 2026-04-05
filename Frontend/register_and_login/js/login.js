function switchTab(index) {
    const tabs = document.querySelectorAll('.tab');
    const forms = document.querySelectorAll('.form-content');
    const roles = ['university', 'student', 'employer'];

    tabs.forEach((tab, i) => {
        const inputs = forms[i].querySelectorAll('input');
        if (i === index) {
            tab.classList.add('active');
            tab.setAttribute('data-role', roles[i]);
            forms[i].classList.add('active');
            forms[i].style.display = 'block';
            inputs.forEach(input => {
                input.required = true;
                input.disabled = false;
            });
        } else {
            tab.classList.remove('active');
            forms[i].classList.remove('active');
            forms[i].style.display = 'none';
            inputs.forEach(input => {
                input.required = false;
                input.disabled = true;
            });
        }
    });
}

document.addEventListener('DOMContentLoaded', () => {
    switchTab(0);

    const loginForm = document.getElementById('loginForm');

    loginForm.addEventListener('submit', async (e) => {
        e.preventDefault();

        const activeTab = document.querySelector('.tab.active');
        const role = activeTab.getAttribute('data-role');

        const data = { type: role };
        let redirectUrl = "";

        // ПУТИ ИСПРАВЛЕНЫ ПО ТВОЕМУ СКРИНШОТУ
        if (role === 'university') {
            data.identifier = document.getElementById('hsCode').value;
            data.password = document.getElementById('vuzPassword').value;
            // Выходим из js/, выходим из register_and_login/, заходим в vuzi/
            redirectUrl = '../vuzi/vuz_page.html';
        }
        else if (role === 'student') {
            data.identifier = document.getElementById('diplomCode').value;
            data.password = document.getElementById('studentPassword').value;

            // ПУТЬ ПО ТВОЕМУ СКРИНШОТУ:
            // 1. Папка называется studen_lk (без 't' в конце)
            // 2. Файл называется student.html
            redirectUrl = '../studen_lk/student.html';
        }

        else if (role === 'employer') {
            data.identifier = document.getElementById('email').value;
            data.password = document.getElementById('employerPassword').value;
            // Пока ведем на главную или создай папку employer, если её еще нет
            redirectUrl = '../index.html';
        }

        try {
            const response = await fetch('http://localhost:8080/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(data)
            });

            if (response.ok) {
                const result = await response.json();

                localStorage.setItem('userType', role);
                localStorage.setItem('userName', result.name || data.identifier);
                localStorage.setItem('userIdentifier', result.identifier || data.identifier);

                window.location.href = redirectUrl;
            } else {
                const errorText = await response.text();
                alert('Ошибка входа: ' + errorText);
            }
        } catch (err) {
            console.error('Ошибка:', err);
            alert('Нет связи с сервером');
        }
    });
});