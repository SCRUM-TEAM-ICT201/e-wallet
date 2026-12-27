// Bouton « œil » : afficher ou masquer le mot de passe saisi. Rien n'est enregistré.
(function () {
  var OEIL = '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/><path class="barre" d="M4 4l16 16"/></svg>';
  document.querySelectorAll('input[type="password"]').forEach(function (champ) {
    var b = document.createElement('button');
    b.type = 'button';                       // ne valide jamais le formulaire
    b.className = 'oeil';
    b.innerHTML = OEIL;
    champ.parentNode.classList.add('avec-oeil');
    champ.parentNode.appendChild(b);
    champ.setAttribute('autocapitalize', 'off');
    champ.setAttribute('spellcheck', 'false');
    function regler(visible) {
      champ.type = visible ? 'text' : 'password';
      b.classList.toggle('visible', visible);
      b.setAttribute('aria-pressed', visible);
      b.setAttribute('aria-label', visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe');
    }
    regler(false);
    b.addEventListener('click', function () { regler(champ.type === 'password'); champ.focus(); });
    // On remasque avant l'envoi et quand on quitte la page
    if (champ.form) champ.form.addEventListener('submit', function () { regler(false); });
    addEventListener('pagehide', function () { regler(false); });
  });
})();
