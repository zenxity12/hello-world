// Step into Esports - Shared interactions
(function () {
  const qs = (sel, el = document) => el.querySelector(sel);
  const qsa = (sel, el = document) => Array.from(el.querySelectorAll(sel));

  // Smooth scroll for internal anchors
  qsa('a[href^="#"]').forEach(anchor => {
    anchor.addEventListener('click', (e) => {
      const href = anchor.getAttribute('href');
      if (href && href.length > 1) {
        const target = qs(href);
        if (target) {
          e.preventDefault();
          target.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }
      }
    });
  });

  // W3 modal helpers
  window.openModal = function(id) {
    const el = qs(id);
    if (el) el.style.display = 'block';
  };
  window.closeModal = function(id) {
    const el = qs(id);
    if (el) el.style.display = 'none';
  };

  // Simple state store for quiz
  window.Store = {
    set(key, value) { localStorage.setItem(key, JSON.stringify(value)); },
    get(key, fallback = null) { try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; } },
    remove(key) { localStorage.removeItem(key); }
  };
})();
