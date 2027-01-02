(function () {
    'use strict';

    const badges = Array.from(document.querySelectorAll('[data-maintenance-countdown]'));
    if (!badges.length) {
        return;
    }

    const pad = (n) => String(n).padStart(2, '0');

    const formatSeconds = (totalSec) => {
        const s = Math.max(0, Math.floor(totalSec));
        const hours = Math.floor(s / 3600);
        const minutes = Math.floor((s % 3600) / 60);
        const seconds = s % 60;
        if (hours > 0) {
            return `Còn ${pad(hours)}:${pad(minutes)}:${pad(seconds)}`;
        }
        return `Còn ${pad(minutes)}:${pad(seconds)}`;
    };

    const states = badges.map((el) => {
        const initial = parseInt(el.getAttribute('data-maintenance-countdown') || '0', 10);
        return {
            el,
            remaining: Number.isFinite(initial) && initial > 0 ? initial : 0,
        };
    });

    const render = () => {
        let activeCount = 0;
        states.forEach((st) => {
            if (st.remaining <= 0) {
                st.el.textContent = 'Đang đóng máy chủ...';
                return;
            }
            st.el.textContent = formatSeconds(st.remaining);
            activeCount += 1;
        });
        return activeCount;
    };

    if (render() === 0) {
        return;
    }

    const timer = window.setInterval(() => {
        states.forEach((st) => {
            if (st.remaining > 0) {
                st.remaining -= 1;
            }
        });
        if (render() === 0) {
            window.clearInterval(timer);
        }
    }, 1000);
})();
