document.addEventListener('DOMContentLoaded', async () => {
    // 1. Получаем данные из localStorage, которые мы сохранили в login.js
    const userName = localStorage.getItem('userName'); // "Иванов Иван"
    const userIdentifier = localStorage.getItem('userIdentifier'); // Номер диплома
    const userType = localStorage.getItem('userType');

    // Проверка авторизации
    if (!userIdentifier || userType !== 'student') {
        window.location.href = '../register_and_login/login.html';
        return;
    }

    // 2. Отображаем базовые данные сразу
    document.getElementById('headerUserName').textContent = userName;
    document.getElementById('diplomaSearchInput').value = userIdentifier;
    document.getElementById('displayFio').textContent = userName;

    // 3. Загружаем доп. данные с бэкенда (ВУЗ и т.д.)
    try {
        const response = await fetch(`http://localhost:8080/api/students/${userIdentifier}`);
        if (response.ok) {
            const studentData = await response.json();
            // Подставляем название ВУЗа
            document.getElementById('displayUniversity').textContent = studentData.universityName || "Не указан";
        } else {
            document.getElementById('displayUniversity').textContent = "Данные ВУЗа уточняются";
        }
    } catch (err) {
        console.error("Ошибка при получении данных студента:", err);
        document.getElementById('displayUniversity').textContent = "Сервер недоступен";
    }

    // 4. Генерируем QR-код
    // В QR зашиваем ссылку на проверку этого диплома
    const verificationUrl = `https://verdi.app/verify/${userIdentifier}`;
    new QRCode(document.getElementById("qrcode"), {
        text: verificationUrl,
        width: 120,
        height: 120,
        colorDark : "#000000",
        colorLight : "#ffffff",
        correctLevel : QRCode.CorrectLevel.H
    });
});

// --- ЛОГИКА ГЕНЕРАЦИИ ССЫЛОК ---

let selectedHours = 12;

function setTime(element) {
    // Снимаем активный класс со всех кнопок
    document.querySelectorAll('.time-btn').forEach(btn => btn.classList.remove('active'));
    // Добавляем нажатой
    element.classList.add('active');
    selectedHours = element.getAttribute('data-hours');
}

function generateLink() {
    const userIdentifier = localStorage.getItem('userIdentifier');
    const linkGenBlock = document.getElementById('link-gen');
    const linkInput = document.getElementById('generatedLinkInput');

    // Формируем временную ссылку (имитация для фронта)
    const baseUrl = window.location.origin;
    const tempToken = btoa(userIdentifier + Date.now()).substring(0, 12);
    const finalUrl = `${baseUrl}/verify?token=${tempToken}&exp=${selectedHours}h`;

    linkInput.value = finalUrl;
    linkGenBlock.style.display = 'flex';
}

function copyLink() {
    const linkInput = document.getElementById('generatedLinkInput');
    linkInput.select();
    document.execCommand('copy');

}