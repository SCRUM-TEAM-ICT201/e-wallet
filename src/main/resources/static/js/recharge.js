// Règles de saisie d'une recharge selon la devise. Le serveur revérifie tout.
(function () {
  var form = document.getElementById('form-recharge');
  if (!form) return;
  var devise = form.elements.currency, montant = form.elements.amount;
  function regler() {
    var xaf = devise.value === 'XAF';
    montant.min = xaf ? '100' : '0.01';
    montant.step = xaf ? '1' : '0.01';
    document.getElementById('aide-amount').textContent = xaf ? '100 XAF au minimum, sans décimales.' : 'Deux décimales au maximum.';
  }
  devise.addEventListener('change', regler);
  addEventListener('pageshow', regler);
})();
