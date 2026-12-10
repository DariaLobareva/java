// =========================================================
// Вкус Италии — скрипты сайта
// =========================================================

// Код запускается, когда страница полностью загрузилась
document.addEventListener('DOMContentLoaded', () => {

    // ---------- 1. Шапка меняет вид при прокрутке ----------
    const header = document.getElementById('header');

    const updateHeader = () => {
        if (window.scrollY > 50) {
            header.classList.add('header--scrolled');
        } else {
            header.classList.remove('header--scrolled');
        }
    };

    if (header) {
        updateHeader();
        window.addEventListener('scroll', updateHeader);
    }

    // ---------- 2. Мобильное меню (кнопка-бургер) ----------
    const burger = document.getElementById('burger');
    const nav = document.getElementById('nav');

    if (burger && nav) {
        burger.addEventListener('click', () => {
            nav.classList.toggle('nav--open');
            burger.classList.toggle('burger--open');
        });

        // после клика по пункту меню закрываем его
        nav.querySelectorAll('a').forEach(link => {
            link.addEventListener('click', () => {
                nav.classList.remove('nav--open');
                burger.classList.remove('burger--open');
            });
        });
    }

    // ---------- 3. Увеличение фото по клику ----------
    // Работает для любой картинки с атрибутом data-lightbox (блюда, фото меню)
    const lightbox = document.getElementById('lightbox');

    if (lightbox) {
        const lightboxImg = lightbox.querySelector('.lightbox__img');

        document.querySelectorAll('[data-lightbox]').forEach(img => {
            img.addEventListener('click', () => {
                lightboxImg.src = img.src;
                lightboxImg.alt = img.alt;
                lightbox.classList.add('lightbox--open');
            });
        });

        const closeLightbox = () => lightbox.classList.remove('lightbox--open');

        // закрыть по клику на фон или на крестик
        lightbox.addEventListener('click', (event) => {
            if (event.target !== lightboxImg) {
                closeLightbox();
            }
        });

        // закрыть по клавише Esc
        document.addEventListener('keydown', (event) => {
            if (event.key === 'Escape') {
                closeLightbox();
            }
        });
    }

    // ---------- 4. Плавное появление блоков при прокрутке ----------
    const revealItems = document.querySelectorAll('.reveal');

    if ('IntersectionObserver' in window) {
        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('reveal--visible');
                    observer.unobserve(entry.target);   // показываем один раз
                }
            });
        }, { threshold: 0.15 });

        revealItems.forEach(item => observer.observe(item));
    } else {
        // старый браузер — просто показываем всё сразу
        revealItems.forEach(item => item.classList.add('reveal--visible'));
    }

    // ---------- 5. Подтверждение перед удалением и отменой ----------
    // Для форм с атрибутом data-confirm="Текст вопроса"
    document.querySelectorAll('form[data-confirm]').forEach(form => {
        form.addEventListener('submit', (event) => {
            if (!confirm(form.dataset.confirm)) {
                event.preventDefault();   // пользователь нажал «Отмена» — форму не отправляем
            }
        });
    });

    // ---------- 6. Нельзя выбрать прошедшую дату ----------
    // Для полей <input type="date" data-min-today>
    const today = new Date();
    const pad = (n) => String(n).padStart(2, '0');
    const todayStr = today.getFullYear() + '-' + pad(today.getMonth() + 1) + '-' + pad(today.getDate());

    document.querySelectorAll('input[type="date"][data-min-today]').forEach(input => {
        input.min = todayStr;
        if (!input.value) {
            input.value = todayStr;   // по умолчанию — сегодня
        }
    });

    // ---------- 7. Время бронирования: в часы работы, «до» позже «с» ----------
    // Границы min/max (часы работы ресторана) задаёт шаблон, сервер проверяет их ещё раз
    const startInput = document.getElementById('start');
    const endInput = document.getElementById('end');

    if (startInput && endInput && startInput.type === 'time') {
        const toMinutes = (value) => {
            const [h, m] = value.split(':').map(Number);
            return h * 60 + m;
        };
        const toTime = (minutes) => pad(Math.floor(minutes / 60)) + ':' + pad(minutes % 60);

        const checkTimes = () => {
            startInput.setCustomValidity('');
            endInput.setCustomValidity('');
            const hours = startInput.min && startInput.max
                ? 'Ресторан работает с ' + startInput.min + ' до ' + startInput.max : '';
            if (startInput.value && hours && (startInput.value < startInput.min || startInput.value >= startInput.max)) {
                startInput.setCustomValidity(hours);
            }
            if (endInput.value && hours && (endInput.value <= endInput.min || endInput.value > endInput.max)) {
                endInput.setCustomValidity(hours);
            } else if (startInput.value && endInput.value && endInput.value <= startInput.value) {
                endInput.setCustomValidity('Время окончания должно быть позже времени начала');
            }
        };

        // выбрали начало — «до» по умолчанию на 2 часа позже, но не позже закрытия
        startInput.addEventListener('change', () => {
            if (startInput.value && (!endInput.value || endInput.value <= startInput.value)) {
                let end = toMinutes(startInput.value) + 120;
                if (endInput.max) {
                    end = Math.min(end, toMinutes(endInput.max));
                }
                endInput.value = toTime(end);
            }
            checkTimes();
        });
        endInput.addEventListener('change', checkTimes);
        endInput.addEventListener('input', checkTimes);
        startInput.addEventListener('input', checkTimes);
        checkTimes();
    }

    // ---------- 8. Сообщения об успехе исчезают через 5 секунд ----------
    document.querySelectorAll('.alert--success').forEach(alert => {
        setTimeout(() => {
            alert.style.transition = 'opacity 0.5s';
            alert.style.opacity = '0';
            setTimeout(() => alert.remove(), 500);
        }, 5000);
    });
});