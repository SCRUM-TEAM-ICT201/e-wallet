// Règles de saisie d'une recharge selon la devise.
// Le serveur vérifie également toutes ces règles.
(function () {
  var form = document.getElementById('form-recharge');
  if (!form) return;

  var devise = form.elements.currency;
  var montant = form.elements.amount;
  var aide = document.getElementById('aide-amount');

  function regler() {
    var xaf = devise.value === 'XAF';

    // Montant minimum autorisé selon la devise.
    montant.min = xaf ? '100' : '1';

    // Nombre de décimales autorisées.
    montant.step = xaf ? '1' : '0.01';

    // Message d'aide adapté à la devise sélectionnée.
    aide.textContent = xaf
      ? '100 XAF au minimum, sans décimales.'
      : '1 ' + devise.value + ' au minimum, deux décimales maximum.';
  }

  devise.addEventListener('change', regler);
  window.addEventListener('pageshow', regler);

  // Appliquer les règles dès le chargement.
  regler();
})();