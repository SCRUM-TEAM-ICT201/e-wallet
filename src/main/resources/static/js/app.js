// Comportements communs.
(function () {
  function tous(selecteur, action) { document.querySelectorAll(selecteur).forEach(action); }

  // Avis : court message d'état en haut de l'écran. Les erreurs restent jusqu'à leur fermeture.
  var zone = document.createElement('div');
  zone.className = 'avis-zone';
  zone.setAttribute('role', 'status');
  document.body.appendChild(zone);
  function installer(avis) {
    var fermer = document.createElement('button');
    fermer.type = 'button';
    fermer.setAttribute('aria-label', 'Fermer');
    fermer.innerHTML = '<svg class="i" aria-hidden="true"><use href="#i-fermer"></use></svg>';
    fermer.addEventListener('click', function () { avis.remove(); });
    avis.appendChild(fermer);
    if (avis.classList.contains('avis-erreur')) return;
    var minuteur;
    function lancer() { minuteur = setTimeout(function () { avis.remove(); }, 6000); }
    avis.addEventListener('mouseenter', function () { clearTimeout(minuteur); });
    avis.addEventListener('mouseleave', lancer);
    lancer();
  }
  function avis(texte) {
    var a = document.createElement('p');
    a.className = 'avis avis-local';
    a.innerHTML = '<svg class="i" aria-hidden="true"><use href="#i-coche"></use></svg><span></span>';
    a.querySelector('span').textContent = texte;
    var ancien = zone.querySelector('.avis-local');
    if (ancien) ancien.remove();
    zone.appendChild(a);
    installer(a);
  }
  tous('.avis', function (a) { zone.appendChild(a); installer(a); });   // messages envoyés par le serveur

  // Chargement : barre en haut de page et bouton occupé, avec le texte de data-attente
  var barre = document.createElement('div');
  barre.className = 'chargement';
  barre.hidden = true;
  document.body.appendChild(barre);
  function occuper(form, bouton) {
    barre.hidden = false;
    bouton = bouton || form.querySelector('button[type="submit"]');
    if (!bouton) return;
    bouton.disabled = true;
    bouton.setAttribute('aria-busy', 'true');
    if (bouton.dataset.attente) { bouton.dataset.texte = bouton.textContent; bouton.textContent = bouton.dataset.attente; }
  }
  addEventListener('pageshow', function () {
    barre.hidden = true;
    tous('[aria-busy="true"]', function (b) {
      b.disabled = false;
      b.removeAttribute('aria-busy');
      if (b.dataset.texte) b.textContent = b.dataset.texte;
    });
  });
  document.addEventListener('submit', function (e) { if (!e.defaultPrevented && e.target.method !== 'dialog') occuper(e.target, e.submitter); });
  document.addEventListener('click', function (e) {
    var a = e.target.closest('a[href]');
    if (!a || e.defaultPrevented || e.button || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey || a.target) return;
    if (a.origin === location.origin && a.pathname + a.search !== location.pathname + location.search) barre.hidden = false;
  });
  window.EWalletUI = { avis: avis, occuper: occuper };

  // Après une connexion réussie, la première page ouverte le confirme
  try {
    var compte = document.querySelector('.compte strong');
    if (sessionStorage.getItem('ewallet-connexion') && compte) avis('Connecté en tant que ' + compte.textContent);
    sessionStorage.removeItem('ewallet-connexion');
    tous('form[data-connexion]', function (f) { f.addEventListener('submit', function () { sessionStorage.setItem('ewallet-connexion', '1'); }); });
  } catch (e) { /* stockage indisponible */ }

  // Bouton de thème : part du réglage du système, puis mémorise le choix
  var racine = document.documentElement, systeme = matchMedia('(prefers-color-scheme: dark)');
  function sombre() { return racine.dataset.theme ? racine.dataset.theme === 'sombre' : systeme.matches; }
  function nommer() {
    tous('[data-theme-bascule]', function (b) { b.title = sombre() ? 'Passer au thème clair' : 'Passer au thème sombre'; b.setAttribute('aria-label', b.title); });
  }
  tous('[data-theme-bascule]', function (b) {
    b.addEventListener('click', function () {
      racine.dataset.theme = sombre() ? 'clair' : 'sombre';
      try { localStorage.setItem('ewallet-theme', racine.dataset.theme); } catch (e) { /* stockage indisponible */ }
      nommer();
      avis(sombre() ? 'Thème sombre activé' : 'Thème clair activé');
    });
  });
  systeme.addEventListener('change', nommer);
  nommer();

  // <button data-voir="id"> : afficher ou masquer un mot de passe
  tous('[data-voir]', function (bouton) {
    var champ = document.getElementById(bouton.dataset.voir);
    function regler(visible) {
      champ.type = visible ? 'text' : 'password';
      bouton.setAttribute('aria-pressed', visible);
      bouton.setAttribute('aria-label', visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe');
    }
    bouton.addEventListener('click', function () { regler(champ.type === 'password'); champ.focus(); });
    champ.form.addEventListener('submit', function () { regler(false); });
  });

  // <form data-confirmer="question"> : fenêtre de confirmation
  tous('form[data-confirmer]', function (form) {
    form.addEventListener('submit', function (e) {
      if (form.dataset.accord) return;
      e.preventDefault();
      var action = form.querySelector('button[type="submit"]').textContent.trim();
      var d = document.createElement('dialog');
      d.innerHTML = '<h2></h2><p></p><div class="actions"><button class="bouton" value="oui"></button><button class="bouton-secondaire">Annuler</button></div>';
      d.querySelector('h2').textContent = form.dataset.confirmer;
      d.querySelector('p').textContent = form.dataset.precision || '';
      d.querySelector('.bouton').textContent = action;
      d.addEventListener('click', function (clic) {
        if (clic.target.tagName !== 'BUTTON') return;
        d.close();
        if (clic.target.value === 'oui') { form.dataset.accord = '1'; occuper(form); form.submit(); }
      });
      d.addEventListener('close', function () { d.remove(); });
      document.body.appendChild(d);
      d.showModal();
    });
    addEventListener('pageshow', function () { delete form.dataset.accord; });
  });

  // <input type="password" data-aide="id"> : longueur du mot de passe, et verrouillage des majuscules
  tous('input[type="password"]', function (champ) {
    var aide = document.getElementById(champ.dataset.aide), maj = document.getElementById(champ.id + '-maj');
    if (aide) champ.addEventListener('input', function () {
      var reste = champ.minLength - champ.value.length;
      aide.textContent = reste > 0 ? 'Encore ' + reste + ' caractère' + (reste > 1 ? 's' : '') + '.' : 'Longueur suffisante.';
      aide.classList.toggle('valide', reste <= 0);
    });
    if (maj) ['keydown', 'keyup'].forEach(function (t) {
      champ.addEventListener(t, function (e) { if (e.getModifierState) maj.hidden = !e.getModifierState('CapsLock'); });
    });
  });

  // Tableaux : sur téléphone, chaque ligne devient une fiche ; data-libelle reprend l'en-tête
  tous('.tableau', function (table) {
    var titres = Array.from(table.tHead.rows[0].cells, function (c) { return c.textContent.trim(); });
    table.setAttribute('role', 'table');
    Array.from(table.rows).forEach(function (l) { l.setAttribute('role', 'row'); });
    Array.from(table.tHead.rows[0].cells).forEach(function (c) { c.setAttribute('role', 'columnheader'); });
    Array.from(table.tBodies[0].rows).forEach(function (l) {
      Array.from(l.cells).forEach(function (c, i) {
        var valeur = document.createElement('div');
        valeur.append.apply(valeur, c.childNodes);
        c.appendChild(valeur);
        c.dataset.libelle = titres[i];
        c.setAttribute('role', c.tagName === 'TH' ? 'rowheader' : 'cell');
      });
    });
    table.classList.add('fiches');
  });

  // <input data-filtre="id du tableau"> : recherche dans les lignes
  tous('[data-filtre]', function (champ) {
    var lignes = document.querySelectorAll('#' + champ.dataset.filtre + ' tbody tr');
    var vide = document.getElementById(champ.dataset.filtre + '-vide'), total = document.getElementById(champ.dataset.filtre + '-total');
    champ.addEventListener('input', function () {
      var q = champ.value.trim().toLowerCase(), n = 0;
      lignes.forEach(function (l) { l.hidden = l.textContent.toLowerCase().indexOf(q) < 0; if (!l.hidden) n++; });
      vide.hidden = n > 0;
      total.textContent = n + (n > 1 ? ' comptes affichés' : ' compte affiché');
    });
  });

  tous('[data-imprimer]', function (bouton) { bouton.addEventListener('click', function () { avis('Impression en préparation'); print(); }); });
})();
