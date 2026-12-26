// Animation pendant l'envoi. Elle n'annonce aucun succès : seul le serveur décide.
(function () {
  window.animerEnvoi = function (envoyer) {
    if (matchMedia('(prefers-reduced-motion: reduce)').matches) return envoyer();
    var v = document.createElement('div');
    v.className = 'ev-voile';
    v.setAttribute('role', 'status');
    v.innerHTML = '<div class="ev-piste" aria-hidden="true"><span class="ev-bout">Vous</span><span class="ev-bout"></span>' +
      [0, .3, .6, .9].map(function (d) { return '<i class="ev-piece" style="animation-delay:' + d + 's"></i>'; }).join('') +
      '</div><h2>Envoi en cours…</h2><p></p>';
    v.querySelectorAll('.ev-bout')[1].textContent = document.getElementById('deviseCible').value;
    v.querySelector('p').textContent = document.getElementById('c-recu').textContent + ' pour ' + document.getElementById('c-destinataire').textContent;
    document.body.appendChild(v);
    setTimeout(envoyer, 1800);
  };
  addEventListener('pageshow', function (e) {
    if (e.persisted) document.querySelectorAll('.ev-voile').forEach(function (v) { v.remove(); });
  });
})();
