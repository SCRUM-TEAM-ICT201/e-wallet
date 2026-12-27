// Taux de change : phrase de contrôle en clair, date du jour et préremplissage pour une mise à jour.
(function () {
  var form = document.getElementById('form-taux');
  if (!form) return;
  var c = form.elements;

  function actualiser() {
    var identiques = c.deviseSource.value === c.deviseCible.value;
    c.deviseCible.setCustomValidity(identiques ? 'Choisissez deux devises différentes.' : '');
    document.getElementById('phrase-taux').textContent = identiques ? 'Choisissez deux devises différentes.'
      : '1 ' + c.deviseSource.value + ' = ' + (c.taux.value ? c.taux.value.replace('.', ',') : '…') + ' ' + c.deviseCible.value;
  }
  form.addEventListener('input', actualiser);

  if (!c.dateEffet.value) {
    var n = new Date();
    c.dateEffet.value = new Date(n - n.getTimezoneOffset() * 60000).toISOString().slice(0, 16);   // heure locale
  }
  document.querySelectorAll('[data-modifier-taux]').forEach(function (b) {
    b.addEventListener('click', function () {
      c.deviseSource.value = b.dataset.source;
      c.deviseCible.value = b.dataset.cible;
      c.taux.value = b.dataset.taux;
      document.getElementById('titre-taux').textContent = 'Mettre à jour ' + b.dataset.source + ' vers ' + b.dataset.cible;
      actualiser();
      c.taux.focus();
      c.taux.select();
    });
  });
  actualiser();
})();
