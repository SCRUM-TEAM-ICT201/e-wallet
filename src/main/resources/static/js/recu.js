// Page du reçu : met les montants au format français et branche le bouton « Imprimer ».
(function () {
  var EW = window.EW;
  if (!EW) return;

  document.querySelectorAll('[data-valeur]').forEach(function (el) {
    var v = parseFloat(el.getAttribute('data-valeur'));
    var devise = el.getAttribute('data-devise') || '';
    if (!isFinite(v)) return;
    if (el.hasAttribute('data-compte')) EW.compte(el, v, devise);
    else el.textContent = EW.montant(v, devise);
  });

  document.querySelectorAll('[data-imprimer]').forEach(function (b) {
    b.addEventListener('click', function () { window.print(); });
  });
})();
