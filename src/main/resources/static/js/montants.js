// Outils communs aux pages d'argent (transfert, reçu) : format français et animation des chiffres.
// Les montants affichés ici servent à l'AFFICHAGE : les vrais calculs sont refaits côté serveur (BigDecimal).
(function () {
  var EW = (window.EW = window.EW || {});

  EW.reduit = !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);

  // 1234.5 -> "1 234,50"  (min et max : nombre de décimales)
  EW.nombre = function (v, min, max) {
    return Number(v).toLocaleString('fr-FR', { minimumFractionDigits: min, maximumFractionDigits: max });
  };

  // Montant avec 2 décimales au minimum, jusqu'à 4 si elles existent (67,375 reste 67,375).
  EW.montant = function (v, devise) {
    if (!isFinite(v)) return '—';
    var s = EW.nombre(v, 2, 4);
    return devise ? s + ' ' + devise : s;
  };

  // Arrondi au centime « HALF_UP » (0,125 -> 0,13), comme le BigDecimal du serveur.
  EW.arrondi2 = function (x) {
    return Math.round(x * 100 + 1e-7) / 100;
  };

  // Fait « rouler » un nombre de sa valeur actuelle vers la nouvelle.
  EW.compte = function (el, cible, devise) {
    var depart = typeof el._val === 'number' ? el._val : 0;
    el._val = cible;
    if (el._raf) cancelAnimationFrame(el._raf);
    if (EW.reduit || !isFinite(cible) || depart === cible) {
      el.textContent = EW.montant(cible, devise);
      return;
    }
    var t0 = performance.now(), duree = 520;
    (function pas(t) {
      var p = Math.min(1, (t - t0) / duree);
      var e = 1 - Math.pow(1 - p, 3);
      if (p < 1) {
        el.textContent = EW.nombre(depart + (cible - depart) * e, 2, 2) + (devise ? ' ' + devise : '');
        el._raf = requestAnimationFrame(pas);
      } else {
        el.textContent = EW.montant(cible, devise);
      }
    })(t0);
  };
})();
