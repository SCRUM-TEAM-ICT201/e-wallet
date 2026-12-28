// Les sections apparaissent au défilement. Sans JavaScript, tout reste visible.
document.addEventListener('DOMContentLoaded', function () {
  if (!('IntersectionObserver' in window) || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  var blocs = document.querySelectorAll('.contenu .tete, .contenu .bandeau, .contenu .carte, .contenu .filtres, ' +
    '.ouverture > div, .ouverture > .photo, .bande > h2, .bande > .chapeau, .simulation > *, .etapes > *, .espaces article, .appel > *, .acces main');
  var vus = new IntersectionObserver(function (entrees) {
    var rang = 0;
    entrees.forEach(function (e) {
      if (!e.isIntersecting) return;
      e.target.style.transitionDelay = (rang++ * 90) + 'ms';
      e.target.classList.add('est-visible');
      vus.unobserve(e.target);
    });
  }, { rootMargin: '0px 0px -40px 0px' });
  blocs.forEach(function (b) {
    // un bloc déjà contenu dans un bloc animé n'est pas animé deux fois
    if (b.parentElement.closest('.a-reveler')) return;
    b.classList.add('a-reveler');
    vus.observe(b);
  });
});
