// Comportements communs à toutes les pages :
//  1. bouton de bascule de thème (sombre / clair), mémorisé dans le navigateur
//  2. barre de navigation transparente qui se floute quand on défile
//  3. sections qui apparaissent au défilement (classe .revele)
(function () {
  var d = document.documentElement;

  // 1. Thème
  var boutons = document.querySelectorAll('[data-bascule-theme]');
  function etat() {
    var clair = d.getAttribute('data-theme') === 'clair';
    boutons.forEach(function (b) { b.setAttribute('aria-pressed', clair ? 'true' : 'false'); });
  }
  boutons.forEach(function (b) {
    b.addEventListener('click', function () {
      var suivant = d.getAttribute('data-theme') === 'clair' ? 'sombre' : 'clair';
      d.setAttribute('data-theme', suivant);
      try { localStorage.setItem('ewallet-theme', suivant); } catch (e) { /* ignoré */ }
      etat();
    });
  });
  etat();

  // 2. Barre de navigation
  var nav = document.querySelector('.nav');
  function majNav() {
    if (nav) nav.classList.toggle('nav--defile', window.scrollY > 8);
  }
  window.addEventListener('scroll', majNav, { passive: true });
  majNav();

  // 3. Apparition au défilement
  var elements = document.querySelectorAll('.revele');
  if (!('IntersectionObserver' in window)) {
    elements.forEach(function (e) { e.classList.add('visible'); });
    return;
  }
  var observateur = new IntersectionObserver(function (entrees) {
    entrees.forEach(function (entree) {
      if (entree.isIntersecting) {
        entree.target.classList.add('visible');
        observateur.unobserve(entree.target);
      }
    });
  }, { threshold: 0.15, rootMargin: '0px 0px -40px 0px' });
  elements.forEach(function (e) { observateur.observe(e); });
})();
