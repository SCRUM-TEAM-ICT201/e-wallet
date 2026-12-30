// Pièces en arrière-plan, et animation de l'argent entre deux téléphones pendant l'envoi.
(function () {
  if (matchMedia('(prefers-reduced-motion: reduce)').matches) { window.animerEnvoi = function (suite) { suite(); }; return; }
  function el(classe, texte) { var e = document.createElement('div'); e.className = classe; if (texte) e.textContent = texte; return e; }
  var fond = el('fond-pieces');
  fond.setAttribute('aria-hidden', 'true');
  ['XAF', '$', '€', 'F', 'USD', 'EUR', 'XAF', '$', '€', 'F'].forEach(function (t, i) {
    var p = el('piece-fond', t);
    p.style.cssText = 'left:' + (i * 10 + 3) + '%;animation-duration:' + (18 + i % 4 * 5) + 's;animation-delay:-' + i * 3 + 's';
    fond.appendChild(p);
  });
  document.body.prepend(fond);

  // Envoi : l'argent passe d'un téléphone à l'autre, dans la page de transfert
  window.animerEnvoi = function (suite) {
    var duo = document.getElementById('duo');
    if (!duo) return suite();
    function lire(id) { var e = document.getElementById(id); return e ? e.textContent.trim() : ''; }
    document.getElementById('duo-lui').textContent = lire('c-destinataire') || 'Destinataire';
    document.getElementById('duo-debit').textContent = '− ' + lire('c-total');
    document.getElementById('duo-credit').textContent = '+ ' + lire('c-converti');
    duo.scrollIntoView({ block: 'center', behavior: 'smooth' });
    duo.classList.add('en-envoi');
    for (var k = 0; k < 7; k++) {
      var piece = el('piece-vol', 'F');
      piece.setAttribute('aria-hidden', 'true');
      piece.style.animationDelay = (.5 + k * .18) + 's';
      duo.appendChild(piece);
    }
    setTimeout(suite, 3300);
  };
  var champ = document.getElementById('destinataire'), lui = document.getElementById('duo-lui');
  if (champ && lui) champ.addEventListener('input', function () { lui.textContent = champ.value.trim() || 'Destinataire'; });
  addEventListener('pageshow', function (e) {
    var duo = document.getElementById('duo');
    if (!e.persisted || !duo) return;
    duo.classList.remove('en-envoi');
    duo.querySelectorAll('.piece-vol').forEach(function (p) { p.remove(); });
  });
})();
