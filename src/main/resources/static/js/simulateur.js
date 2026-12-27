// Simulateur de la page d'accueil.
(function () {
  var form = document.getElementById('simulateur'), E = window.EWallet;
  if (!form || !E) return;
  var p = E.parametres(form);
  function $(id) { return document.getElementById('s-' + id); }

  function actualiser() {
    var src = $('source').value, dst = $('cible').value, texte = $('montant').value;
    var erreur = E.controler(p, texte, src, dst), m = E.lire(texte);
    $('erreur').textContent = erreur;
    $('erreur').hidden = !erreur;
    $('taux').textContent = E.libelleTaux(p, src, dst);
    var c = !erreur && m ? E.calculer(p, m, src, dst) : null;
    ['frais', 'taxe', 'total'].forEach(function (n) { $(n).textContent = c ? E.argent(c[n], src) : '—'; });
    $('converti').textContent = c ? E.nombre(c.converti, dst) : '—';
  }
  form.addEventListener('input', actualiser);
  addEventListener('pageshow', actualiser);
})();
