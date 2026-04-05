/**
 * Динамическое добавление стилей для автокомплита (чтобы не лезть в CSS)
 */
const injectStyles = () => {
    const style = document.createElement('style');
    style.innerHTML = `
        .autocomplete-wrapper { position: relative; width: 100%; }
        .suggestions-list {
            position: absolute; top: 100%; left: 0; right: 0;
            background: #fff; border: 1px solid #ccc; border-radius: 4px;
            max-height: 200px; overflow-y: auto; z-index: 9999;
            box-shadow: 0 4px 8px rgba(0,0,0,0.1); display: none;
        }
        .suggestion-item {
            padding: 10px; cursor: pointer; border-bottom: 1px solid #eee;
            color: #333; font-family: sans-serif;
        }
        .suggestion-item:hover { background: #f0f0f0; }
    `;
    document.head.appendChild(style);
};

/**
 * Переключение вкладок (ВУЗ / Студент / Работодатель)
 */
function switchTab(index) {
    const tabs = document.querySelectorAll('.tab');
    const forms = document.querySelectorAll('.form');
    const typeInput = document.getElementById('type');
    const types = ['university', 'student', 'employer'];

    if (typeInput) typeInput.value = types[index];

    tabs.forEach(tab => tab.classList.remove('active'));
    if(tabs[index]) tabs[index].classList.add('active');

    forms.forEach((form, i) => {
        const isActive = (i === index);
        form.classList.toggle('active', isActive);
        form.style.display = isActive ? 'block' : 'none';

        form.querySelectorAll('input').forEach(input => {
            if (input.type !== 'hidden') {
                input.required = isActive;
                input.disabled = !isActive;
            }
        });
    });
}


function setupAutocomplete(inputId, suggestionsId) {
    const input = document.getElementById(inputId);
    const suggestionsContainer = document.getElementById(suggestionsId);

    if (!input || !suggestionsContainer) return;

    input.addEventListener('input', async () => {
        const query = input.value.trim();
        if (query.length < 3) {
            suggestionsContainer.style.display = 'none';
            return;
        }

        try {
            const response = await fetch(`http://localhost:8080/api/dict/universities?query=${encodeURIComponent(query)}`);
            const uniList = await response.json();

            if (uniList.length > 0) {
                suggestionsContainer.innerHTML = '';
                suggestionsContainer.style.display = 'block';

                uniList.forEach(fullName => {
                    const item = document.createElement('div');
                    item.className = 'suggestion-item';
                    item.textContent = fullName;
                    item.onclick = () => {
                        input.value = fullName;
                        suggestionsContainer.style.display = 'none';
                    };
                    suggestionsContainer.appendChild(item);
                });
            } else {
                suggestionsContainer.style.display = 'none';
            }
        } catch (err) {
            console.error("Ошибка загрузки словаря:", err);
        }
    });
}

document.addEventListener('DOMContentLoaded', () => {
    injectStyles(); // Внедряем стили программно
    switchTab(0);

    // Инициализируем автокомплиты для разных форм
    setupAutocomplete('uniNameSearch', 'uniSuggestions');
    setupAutocomplete('hsSearch', 'suggestions');

    // Скрытие при клике вне
    document.addEventListener('click', (e) => {
        if (!e.target.closest('.autocomplete-wrapper')) {
            document.querySelectorAll('.suggestions-list').forEach(el => el.style.display = 'none');
        }
    });

    const regForm = document.getElementById('registrationForm');
    if (regForm) {
        regForm.addEventListener('submit', async (e) => {
            e.preventDefault();

            const typeValue = document.getElementById('type').value;
            const activeForm = document.querySelector('.form.active');
            const data = { type: typeValue };

            activeForm.querySelectorAll('input').forEach(input => {
                if (!input.name || input.name === 'confirm_password' || input.disabled) return;

                if (input.name === 'fio' && typeValue === 'student') {
                    const parts = input.value.trim().split(/\s+/);
                    data['surname'] = parts[0] || '';
                    data['name'] = parts[1] || '';
                    data['middle_name'] = parts.slice(2).join(' ') || '';
                }
                else if (input.name === 'diplomCode' || input.name === 'hsCode' || input.name === 'email') {
                    data['identifier'] = input.value;
                }
                else if (input.id === 'hsSearch') {
                    // Критично: передаем ХЭШ ВУЗа, а не просто текст
                    data['hs_code'] = input.dataset.hsCode || input.value;
                }
                else {
                    data[input.name] = input.value;
                }
            });

            // Проверка паролей
            const pass = activeForm.querySelector('input[name="password"]').value;
            const conf = activeForm.querySelector('input[name="confirm_password"]').value;
            if (pass !== conf) {
                alert("Пароли не совпадают!");
                return;
            }

            try {
                const response = await fetch('http://localhost:8080/api/auth/register', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(data)
                });

                if (response.ok) {
                    const userData = await response.json(); // Предположим, бэкенд шлет {identifier, name}

                    // Сохраняем в сессию для ЛК
                    localStorage.setItem('userIdentifier', data['identifier']);
                    localStorage.setItem('userName', data['surname'] + ' ' + data['name']);
                    localStorage.setItem('userType', typeValue);

                    // Редиректы
                    if (typeValue === 'student') window.location.href = '../studen_lk/student.html';
                    else if (typeValue === 'university') window.location.href = '../vuzi/vuz_page.html';
                    else window.location.href = '../index.html';
                } else {
                    const errText = await response.text();
                    alert("Ошибка: " + errText);
                }
            } catch (err) {
                console.error("Ошибка регистрации:", err);
            }
        });
    }
});