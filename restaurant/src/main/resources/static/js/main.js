document.addEventListener('DOMContentLoaded', () => {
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

    const burger = document.getElementById('burger');
    const nav = document.getElementById('nav');

    if (burger && nav) {
        burger.addEventListener('click', () => {
            nav.classList.toggle('nav--open');
            burger.classList.toggle('burger--open');
        });

        nav.querySelectorAll('a').forEach(link => {
            link.addEventListener('click', () => {
                nav.classList.remove('nav--open');
                burger.classList.remove('burger--open');
            });
        });
    }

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

        lightbox.addEventListener('click', (event) => {
            if (event.target !== lightboxImg) {
                closeLightbox();
            }
        });

        document.addEventListener('keydown', (event) => {
            if (event.key === 'Escape') {
                closeLightbox();
            }
        });
    }

    const revealItems = document.querySelectorAll('.reveal');

    if ('IntersectionObserver' in window) {
        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('reveal--visible');
                    observer.unobserve(entry.target);
                }
            });
        }, { threshold: 0.15 });

        revealItems.forEach(item => observer.observe(item));
    } else {
        revealItems.forEach(item => item.classList.add('reveal--visible'));
    }

    document.querySelectorAll('form[data-confirm]').forEach(form => {
        form.addEventListener('submit', (event) => {
            if (!confirm(form.dataset.confirm)) {
                event.preventDefault();
            }
        });
    });

    const today = new Date();
    const pad = (n) => String(n).padStart(2, '0');
    const todayStr = today.getFullYear() + '-' + pad(today.getMonth() + 1) + '-' + pad(today.getDate());

    document.querySelectorAll('input[type="date"][data-min-today]').forEach(input => {
        input.min = todayStr;
        if (!input.value) {
            input.value = todayStr;
        }
    });

    const startSelect = document.getElementById('start');
    const endSelect = document.getElementById('end');

    if (startSelect && endSelect && startSelect.tagName === 'SELECT') {
        const toMinutes = (value) => {
            const [h, m] = value.split(':').map(Number);
            return h * 60 + m;
        };
        const endTimes = [...endSelect.options].map(o => o.value).filter(v => v);
        let endTouched = !!endSelect.value;

        endSelect.addEventListener('change', () => {
            endTouched = true;
        });

        const syncEnd = () => {
            const start = startSelect.value;
            [...endSelect.options].forEach(option => {
                if (option.value) {
                    option.disabled = !!start && option.value <= start;
                }
            });
            if (!start) {
                return;
            }
            if (!endTouched || !endSelect.value || endSelect.value <= start) {
                const wanted = toMinutes(start) + 120;
                const later = endTimes.filter(t => t > start);
                endSelect.value = later.find(t => toMinutes(t) >= wanted) || later[later.length - 1] || '';
            }
        };

        startSelect.addEventListener('change', syncEnd);
        syncEnd();
    }

    const formatPhone = (value) => {
        let digits = value.replace(/\D/g, '');
        if (!digits) {
            return '';
        }
        if (digits[0] === '8') {
            digits = '7' + digits.slice(1);
        } else if (digits[0] !== '7') {
            digits = '7' + digits;
        }
        digits = digits.slice(0, 11);
        let result = '+7';
        if (digits.length > 1) result += ' (' + digits.slice(1, 4);
        if (digits.length >= 4) result += ')';
        if (digits.length > 4) result += ' ' + digits.slice(4, 7);
        if (digits.length > 7) result += '-' + digits.slice(7, 9);
        if (digits.length > 9) result += '-' + digits.slice(9, 11);
        return result;
    };

    document.querySelectorAll('input[type="tel"]').forEach(input => {
        input.setAttribute('maxlength', '18');
        input.setAttribute('placeholder', '+7 (999) 123-45-67');
        input.addEventListener('input', (event) => {
            if (!(event.inputType || '').startsWith('delete')) {
                input.value = formatPhone(input.value);
            }
        });
        input.addEventListener('blur', () => {
            input.value = formatPhone(input.value);
        });
        if (input.value) {
            input.value = formatPhone(input.value);
        }
    });

    document.querySelectorAll('.alert--success').forEach(alert => {
        setTimeout(() => {
            alert.style.transition = 'opacity 0.5s';
            alert.style.opacity = '0';
            setTimeout(() => alert.remove(), 500);
        }, 5000);
    });
});
