// Comportements communs : menu actif, apparition au défilement, statuts, lignes cliquables
(function () {
  document.querySelectorAll('.menu a').forEach(function (a) {
    if (location.pathname.indexOf(a.getAttribute('href')) === 0) a.setAttribute('aria-current', 'page');
  });
  document.querySelectorAll('.tableau td .etiquette, .tableau td .pastille').forEach(function (e) {
    var t = e.textContent.trim().toLowerCase();
    if (/^(réussie|approuvée)$/.test(t)) e.className = 'badge badge-ok';
    else if (/^(échouée|refusée)$/.test(t)) e.className = 'badge badge-ko';
    else if (t === 'en attente') e.className = 'badge';
  });
  document.querySelectorAll('.tableau tbody tr').forEach(function (tr) {
    var lien = tr.querySelector('a.lien-detail');
    if (!lien) return;
    tr.dataset.lien = '1';
    tr.addEventListener('click', function (e) { if (!e.target.closest('a,button,form')) location.href = lien.href; });
  });
})();

// Apparition au défilement (lu ensuite par ui.js)
document.querySelectorAll('main > section, main > nav, .grille > .carte').forEach(function (e) {
  if (e.offsetHeight < innerHeight) e.classList.add('revele');
});

// Compteurs, icônes de type, répartition et recherche des comptes
(function () {
  var calme = matchMedia('(prefers-reduced-motion: reduce)').matches;
  document.querySelectorAll('.solde-montant, .historique-stats h2').forEach(function (e) {
    var m = e.textContent.trim().match(/^(\d[\d \u202f\u00a0]*)( [A-Z]{3})?$/);
    if (!m || calme) return;
    var but = Number(m[1].replace(/\D/g, '')), texte = e.textContent, debut;
    requestAnimationFrame(function pas(t) {
      debut = debut || t;
      var k = Math.min(1, (t - debut) / 1100);
      e.textContent = k < 1 ? Math.round(but * (1 - Math.pow(1 - k, 3))).toLocaleString('fr-FR') + (m[2] || '') : texte;
      if (k < 1) requestAnimationFrame(pas);
    });
  });
  document.querySelectorAll('#tableTransactions tbody tr').forEach(function (tr) {
    var c = tr.cells[1], t = c.textContent.toLowerCase(), i = document.createElement('span');
    i.className = 'type-icone';
    i.setAttribute('aria-hidden', 'true');
    i.textContent = t.indexOf('envoyé') > -1 ? '↑' : t.indexOf('reçu') > -1 ? '↓' : '+';
    c.prepend(i);
  });
  var zone = document.getElementById('repartition'), champ = document.getElementById('filtre-comptes');
  if (!zone || !champ) return;
  var lignes = [].slice.call(champ.closest('section').querySelectorAll('tbody tr')), n = {};
  lignes.forEach(function (tr) { var r = tr.cells[2].textContent.trim(); n[r] = (n[r] || 0) + 1; });
  Object.keys(n).forEach(function (r) {
    var d = document.createElement('div');
    d.textContent = r + ' · ' + n[r];
    d.style.flexGrow = n[r];
    zone.appendChild(d);
  });
  champ.addEventListener('input', function () {
    var q = champ.value.trim().toLowerCase();
    lignes.forEach(function (tr) { tr.hidden = tr.textContent.toLowerCase().indexOf(q) < 0; });
  });
})();
