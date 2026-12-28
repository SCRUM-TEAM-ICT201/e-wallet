// Formulaire de transfert : aperçu en direct (calcul.js), erreurs près des champs, confirmation.
(function () {
  var form = document.getElementById('form-transfert'), E = window.EWallet;
  if (!form || !E) return;
  function $(id) { return document.getElementById(id); }
  var p = E.parametres(form), d = form.dataset;
  var soldes = { XAF: E.lire(d.soldeXaf) || 0n, USD: E.lire(d.soldeUsd) || 0n, EUR: E.lire(d.soldeEur) || 0n };
  var montant = $('montant'), source = $('deviseSource'), cible = $('deviseCible'), destinataire = $('destinataire');
  var dialogue = $('confirmation'), courant = null;

  function signaler(id, message) {
    $('e-' + id).textContent = message;
    $('e-' + id).hidden = !message;
    $(id).setAttribute('aria-invalid', !!message);
  }

  // Étapes du calcul : elles se cochent l'une après l'autre
  var NOMS = ['montant', 'frais', 'taxe', 'total', 'converti', 'apres'], PAS = 320;
  var niveaux = NOMS.map(function (n) { return document.querySelector('[data-etape="' + n + '"]'); });
  var depart = NOMS.map(function (n) { return $('f-' + n).textContent; });
  var sansAnimation = matchMedia('(prefers-reduced-motion: reduce)'), minuteur = null;

  function statut(texte, genre) {
    $('statut').textContent = texte;
    $('statut').className = 'statut' + (genre ? ' statut-' + genre : '');
  }
  function marquer(i, etat) { niveaux[i].dataset.etat = etat; }
  function vider() {
    clearTimeout(minuteur);
    NOMS.forEach(function (n, i) { marquer(i, ''); $('v-' + n).textContent = '—'; $('f-' + n).textContent = depart[i]; });
    $('v-recoit').textContent = '—';
    $('jauge').style.width = '0';
  }
  // Une étape : formule, valeur, et "refus" si le solde ne suffit pas
  function etapes(m, c, src, dst) {
    var n = function (v, d) { return E.nombre(v, d); }, f = function (v) { return E.format(v, 0, 4); };
    var fixe = f(p.fixeXaf) + ' XAF' + (src === 'XAF' ? '' : ' ÷ ' + f(p.taux[src]));
    var conversion = src === dst
      ? 'Même devise, sans conversion'
      : n(m, src) + ' × '
        + E.format(E.tauxDirect(p, src, dst), 0, 10);
    var reste = soldes[src] - c.total;
    return [
      ['Saisi en ' + src, E.argent(m, src)],
      [n(c.fraisProportionnels, src) + ' + '
        + n(c.fraisFixes, src) + ' fixes',
        E.argent(c.frais, src)],
      [f(p.pctTaxe) + ' % × ' + f(c.fraisExact), E.argent(c.taxe, src)],
      [n(m, src) + ' + ' + n(c.frais, src) + ' + ' + n(c.taxe, src), E.argent(c.total, src)],
      [conversion, E.argent(c.converti, dst)],
      reste < 0n ? ['Il manque', E.argent(-reste, src), true]
        : [n(soldes[src], src) + ' − ' + n(c.total, src), E.argent(reste, src)]
    ];
  }
  function derouler(liste, pas, fin) {
    var i = 0;
    vider();
    function suivante() {
      if (i > 0) {
        marquer(i - 1, liste[i - 1][2] ? 'refus' : 'fait');
        $('v-' + NOMS[i - 1]).textContent = liste[i - 1][1];
        if (NOMS[i - 1] === 'converti') $('v-recoit').textContent = liste[i - 1][1];
        $('jauge').style.width = i / NOMS.length * 100 + '%';
      }
      if (i === NOMS.length) return fin();
      marquer(i, 'encours');
      $('f-' + NOMS[i]).textContent = liste[i][0];
      i++;
      if (pas) minuteur = setTimeout(suivante, pas); else suivante();
    }
    suivante();
  }

  function actualiser(immediat) {
    var src = source.value, dst = cible.value, m = E.lire(montant.value);
    var erreur = E.controler(p, montant.value, src, dst), c = null;
    courant = null;
    $('solde').textContent = 'Disponible : ' + E.argent(soldes[src], src);
    $('maximum').hidden = !p.taux[src] || E.maximum(p, soldes[src], src) === 0n;
    $('v-taux').textContent = E.libelleTaux(p, src, dst);
    vider();
    if (erreur) statut('Saisie à corriger', 'refuse');
    else if (!m) statut('En attente d\'un montant');
    else {
      c = E.calculer(p, m, src, dst);
      var liste = etapes(m, c, src, dst), manque = c.total > soldes[src];
      if (manque) erreur = 'Solde insuffisant : il manque ' + E.argent(c.total - soldes[src], src) + ', frais et taxe compris.';
      else courant = { montant: E.argent(m, src), couts: E.argent(c.frais + c.taxe, src), total: E.argent(c.total, src), converti: E.argent(c.converti, dst), etapes: liste };
      var fin = function () {
        if (d.envoye) statut('Envoyé', 'approuve');
        else if (manque) statut('Solde insuffisant', 'refuse');
        else statut('Prêt à envoyer', 'approuve');
      };
      if (immediat === true || sansAnimation.matches) derouler(liste, 0, fin);
      else {
        statut('Calcul en cours', 'attente');
        minuteur = setTimeout(function () { derouler(liste, PAS, fin); }, 250);   // laisse finir la frappe
      }
    }
    signaler('montant', d.envoye ? '' : erreur);
  }

  form.addEventListener('input', function (e) { if (e.target !== destinataire) actualiser(); });
  destinataire.addEventListener('input', function () { signaler('destinataire', ''); });
  document.querySelectorAll('[data-destinataire]').forEach(function (b) {
    b.addEventListener('click', function () {
      destinataire.value = b.dataset.destinataire;
      signaler('destinataire', '');
      montant.focus();
    });
  });
  $('maximum').addEventListener('click', function () {
    montant.value = E.nombre(E.maximum(p, soldes[source.value], source.value), source.value);
    actualiser();
  });

  form.addEventListener('submit', function (e) {
    e.preventDefault();
    var sansNom = destinataire.value.trim() === '';
    if (sansNom) signaler('destinataire', 'Indiquez à qui envoyer l\'argent.');
    if (!courant && montant.value.trim() === '') signaler('montant', 'Saisissez le montant à envoyer.');
    if (sansNom) return destinataire.focus();
    if (!courant) return montant.focus();
    $('c-destinataire').textContent = destinataire.value.trim();
    ['montant', 'couts', 'total', 'converti'].forEach(function (n) { $('c-' + n).textContent = courant[n]; });
    dialogue.showModal();
  });
  $('c-modifier').addEventListener('click', function () { dialogue.close(); });
  $('c-confirmer').addEventListener('click', function () {
    dialogue.close();
    form.inert = true;
    statut('Envoi en cours', 'attente');
    $('calcul').scrollIntoView({ block: 'nearest', behavior: sansAnimation.matches ? 'auto' : 'smooth' });
    derouler(courant.etapes, sansAnimation.matches ? 0 : PAS, function () {
      // Le serveur attend un nombre sans espace, avec un point
      montant.value = montant.value.replace(/[\s\u00a0\u202f]/g, '').replace(',', '.');
      window.EWalletUI.occuper(form);
      form.submit();
    });
  });
  addEventListener('pageshow', function () { form.inert = false; actualiser(true); });
})();
