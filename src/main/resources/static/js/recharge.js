// EF-03 et EF-04 : contrôles de saisie, anti double envoi, suivi des statuts.
// Le serveur reste seul juge : ces contrôles ne font qu'aider l'utilisateur.
(function () {
  var montant = document.getElementById('amount'), devise = document.getElementById('currency');
  if (!montant || !devise) return;
  var form = montant.form, bouton = form.querySelector('button[type="submit"]');
  function regler() {
    var xaf = devise.value === 'XAF';
    montant.min = xaf ? '100' : '0.01';
    montant.step = xaf ? '1' : '0.01';
    verifier();
  }
  function verifier() {
    var xaf = devise.value === 'XAF', t = montant.value, v = Number(t), m = '';
    if (t !== '') {
      if (v <= 0) m = 'Le montant doit être supérieur à zéro.';
      else if (xaf && v < 100) m = 'Le montant minimum est de 100 XAF.';
      else if (xaf && !Number.isInteger(v)) m = 'Le XAF n’accepte pas de décimales.';
      else if (!/^\d+(\.\d{1,2})?$/.test(t)) m = 'Deux décimales au maximum.';
    }
    montant.setCustomValidity(m);
    montant.setAttribute('aria-invalid', m !== '');
  }
  devise.addEventListener('change', regler);
  montant.addEventListener('input', verifier);
  form.addEventListener('submit', function () { bouton.disabled = true; bouton.textContent = 'Envoi en cours…'; });
  addEventListener('pageshow', function () { bouton.disabled = false; bouton.textContent = 'Envoyer ma demande'; });
  regler();

  // Annonce les demandes traitées depuis la dernière visite (sur ce navigateur)
  try {
    var lignes = document.querySelectorAll('#historique tbody tr');
    var nom = document.querySelector('.nav') ? document.querySelector('.nav').textContent.replace(/\s+/g, ' ').trim() : '';
    var cle = 'recharges:' + nom, avant = JSON.parse(localStorage.getItem(cle) || '{}'), apres = {};
    lignes.forEach(function (tr) {
      var id = tr.cells[0].textContent.trim(), statut = tr.cells[4].textContent.trim();
      apres[id] = statut;
      if (avant[id] === 'En attente' && statut !== 'En attente') {
        var p = document.createElement('p');
        p.className = (statut === 'Approuvée' ? 'message-succes' : 'message-erreur') + ' apparait';
        p.setAttribute('role', 'status');
        p.textContent = 'Votre demande n° ' + id + ' a été ' + statut.toLowerCase() + '.';
        form.closest('section').before(p);
      }
    });
    localStorage.setItem(cle, JSON.stringify(apres));
  } catch (e) { /* stockage indisponible : le tableau reste la référence */ }
})();
