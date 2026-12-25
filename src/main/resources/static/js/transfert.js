// Page de transfert : calcul en direct (frais, taxe, conversion) et confirmation avant l'envoi.
//
// IMPORTANT : ce script ne sert qu'à MONTRER le détail à l'utilisateur. Le serveur refait tous les
// calculs avec BigDecimal et décide du résultat. Les règles (2,5 % + 100 XAF, taxe 19,25 %, taux)
// viennent de l'élément #donnees, rempli par le contrôleur.
(function () {
  var EW = window.EW;
  var form = document.getElementById('form-transfert');
  var donnees = document.getElementById('donnees');
  if (!EW || !form || !donnees) return;

  var d = donnees.dataset;
  function num(v, defaut) { var n = parseFloat(v); return isFinite(n) ? n : defaut; }

  var pctFrais = num(d.pctFrais, 2.5);
  var fixeXaf = num(d.fraisFixeXaf, 100);
  var pctTaxe = num(d.pctTaxe, 19.25);
  // Taux : combien de XAF vaut 1 unité de la devise.
  var taux = { XAF: 1, USD: num(d.usdXaf, NaN), EUR: num(d.eurXaf, NaN) };
  var soldes = { XAF: num(d.soldeXaf, 0), USD: num(d.soldeUsd, 0), EUR: num(d.soldeEur, 0) };
  var tauxOk = isFinite(taux.USD) && isFinite(taux.EUR);

  function $(id) { return document.getElementById(id); }
  var source = $('deviseSource'), cible = $('deviseCible'), montant = $('montant');
  var suffixe = $('montant-devise'), aide = $('solde-hint'), alerteSolde = $('erreur-solde');
  var bouton = $('bouton-envoyer');
  var etapes = document.querySelectorAll('.tr-etape');
  var dlg = $('confirmation');

  // Devise de départ : les listes affichent le solde de chaque portefeuille.
  [].forEach.call(source.options, function (o) {
    o.textContent = o.value + ' — ' + EW.nombre(soldes[o.value] || 0, 0, 2);
  });

  function lireMontant() {
    var t = montant.value.trim().replace(',', '.');
    if (t === '') return { etat: 'vide' };
    if (!/^\d+(\.\d{1,2})?$/.test(t) || parseFloat(t) <= 0) return { etat: 'invalide' };
    return { etat: 'ok', valeur: parseFloat(t), texte: t };
  }

  function calculer(m, src, dst) {
    var propo = m * pctFrais / 100;
    var fixe = fixeXaf / taux[src];               // 100 XAF converti dans la devise de départ
    var frais = propo + fixe;
    var taxe = frais * pctTaxe / 100;             // la taxe porte sur les frais, pas sur le montant
    var total = m + frais + taxe;
    var exact = m * taux[src] / taux[dst];        // seul le montant envoyé est converti
    return {
      m: m, src: src, dst: dst,
      propo: propo, fixe: fixe, frais: frais, taxe: taxe, total: total,
      exact: exact, converti: EW.arrondi2(exact),
      apres: soldes[src] - total
    };
  }

  function libelleTaux(src, dst) {
    if (src === dst) return 'Même devise : aucune conversion';
    if (src === 'XAF') return '1 ' + dst + ' = ' + EW.nombre(taux[dst], 0, 4) + ' XAF';
    if (dst === 'XAF') return '1 ' + src + ' = ' + EW.nombre(taux[src], 0, 4) + ' XAF';
    return '1 ' + src + ' = ' + EW.nombre(taux[src] / taux[dst], 0, 4) + ' ' + dst;
  }

  function formuleConversion(c) {
    if (c.src === c.dst) return 'Même devise : le montant est crédité tel quel.';
    var a = EW.nombre(c.m, 2, 2) + ' ' + c.src;
    var fin = ' = ' + EW.nombre(c.exact, 2, 4) + ' ' + c.dst;
    if (c.src === 'XAF') return a + ' ÷ ' + EW.nombre(taux[c.dst], 0, 4) + fin;
    if (c.dst === 'XAF') return a + ' × ' + EW.nombre(taux[c.src], 0, 4) + fin;
    return a + ' × ' + EW.nombre(taux[c.src], 0, 4) + ' ÷ ' + EW.nombre(taux[c.dst], 0, 4) + fin;
  }

  // ----- Affichage -----
  var etatPrecedent = 'vide';
  var dernier = null;

  function texte(id, t) { $(id).textContent = t; }

  function eteindre() {
    [].forEach.call(etapes, function (li) { li.classList.remove('on', 'tr-etape--alerte'); });
  }

  function allumer() {
    [].forEach.call(etapes, function (li, i) {
      if (EW.reduit) { li.classList.add('on'); return; }
      setTimeout(function () { li.classList.add('on'); }, i * 150);
    });
  }

  function remettreVide(etat) {
    dernier = null;
    etatPrecedent = etat;
    eteindre();
    ['v-frais', 'v-taxe', 'v-total', 'v-conv', 'v-apres'].forEach(function (id) {
      var el = $(id); el._val = undefined; el.textContent = '—';
    });
    var g = $('recu-grand'); g._val = undefined; g.textContent = '—';
    texte('f-frais', pctFrais.toString().replace('.', ',') + ' % du montant + ' + EW.nombre(fixeXaf, 0, 2) + ' XAF de frais fixes');
    texte('f-taxe', EW.nombre(pctTaxe, 0, 4) + ' % des frais (hypothèse de l\'exercice)');
    texte('f-total', 'Montant + frais + taxe');
    texte('f-conv', 'Seul le montant envoyé est converti, pas les frais');
    texte('f-apres', 'Votre solde actuel moins le total débité');
    texte('taux-ligne', etat === 'invalide'
      ? 'Montant invalide : un nombre positif, avec 2 décimales au maximum.'
      : 'Saisissez un montant pour lancer le calcul.');
    alerteSolde.hidden = true;
    bouton.disabled = false;
  }

  function maj() {
    var src = source.value, dst = cible.value;
    suffixe.textContent = src;
    aide.textContent = 'Solde disponible : ' + EW.nombre(soldes[src] || 0, 2, 2) + ' ' + src
      + '. Le montant est celui que vous envoyez, avant frais et taxe.';

    if (!tauxOk) {
      remettreVide('vide');
      texte('taux-ligne', 'Les taux de change ne sont pas disponibles. Contactez l\'administrateur.');
      bouton.disabled = true;
      return;
    }

    var r = lireMontant();
    if (r.etat !== 'ok') { remettreVide(r.etat); return; }

    var c = calculer(r.valeur, src, dst);
    c.texte = r.texte;
    dernier = c;

    texte('f-frais', pctFrais.toString().replace('.', ',') + ' % × ' + EW.nombre(c.m, 2, 2) + ' = ' + EW.nombre(c.propo, 2, 4)
      + ' + frais fixes ' + EW.nombre(c.fixe, 2, 4) + ' ' + src + (src !== 'XAF' ? ' (' + EW.nombre(fixeXaf, 0, 2) + ' XAF)' : ''));
    texte('f-taxe', EW.nombre(pctTaxe, 0, 4) + ' % × ' + EW.nombre(c.frais, 2, 4) + ' (les frais)');
    texte('f-total', EW.nombre(c.m, 2, 2) + ' + ' + EW.nombre(c.frais, 2, 4) + ' + ' + EW.nombre(c.taxe, 2, 4));
    texte('f-conv', formuleConversion(c));
    texte('f-apres', EW.nombre(soldes[src], 2, 2) + ' − ' + EW.nombre(c.total, 2, 4));
    texte('taux-ligne', src === dst ? libelleTaux(src, dst) : 'Taux utilisé : ' + libelleTaux(src, dst));

    EW.compte($('v-frais'), c.frais, src);
    EW.compte($('v-taxe'), c.taxe, src);
    EW.compte($('v-total'), c.total, src);
    EW.compte($('v-conv'), c.converti, dst);
    EW.compte($('v-apres'), EW.arrondi2(c.apres), src);
    EW.compte($('recu-grand'), c.converti, dst);

    if (etatPrecedent !== 'ok') { eteindre(); allumer(); }
    etatPrecedent = 'ok';

    var insuffisant = c.total > soldes[src];
    $('etape-apres').classList.toggle('tr-etape--alerte', insuffisant);
    if (insuffisant) {
      alerteSolde.textContent = 'Solde insuffisant : il manque ' + EW.nombre(c.total - soldes[src], 2, 2) + ' ' + src
        + '. Le total débité (montant + frais + taxe) est de ' + EW.montant(c.total, src) + '.';
      alerteSolde.hidden = false;
    } else {
      alerteSolde.hidden = true;
    }
    bouton.disabled = insuffisant;
  }

  ['input', 'change'].forEach(function (ev) {
    montant.addEventListener(ev, maj);
    source.addEventListener(ev, maj);
    cible.addEventListener(ev, maj);
  });

  // ----- Confirmation avant l'envoi -----
  var confirme = false;

  function remplirConfirmation(c) {
    texte('c-destinataire', $('destinataire').value.trim());
    texte('c-envoye', EW.montant(c.m, c.src));
    texte('c-fraistaxe', EW.montant(c.frais + c.taxe, c.src));
    texte('c-total', EW.montant(c.total, c.src));
    texte('c-recu', EW.montant(c.converti, c.dst));
    texte('c-taux', libelleTaux(c.src, c.dst));
  }

  form.addEventListener('submit', function (e) {
    if (confirme) return;                       // deuxième passage : on envoie vraiment
    if (!dernier || typeof dlg.showModal !== 'function') return;  // sans fenêtre : envoi direct
    e.preventDefault();
    remplirConfirmation(dernier);
    dlg.showModal();
  });

  $('c-modifier').addEventListener('click', function () { dlg.close(); montant.focus(); });

  $('c-confirmer').addEventListener('click', function () {
    confirme = true;
    montant.value = dernier.texte;              // le serveur reçoit un nombre avec un point : 2500.50
    dlg.close();
    bouton.disabled = true;
    bouton.textContent = 'Envoi en cours…';
    window.animerEnvoi ? window.animerEnvoi(function () { form.submit(); }) : form.submit();
  });

  // Retour arrière du navigateur : on remet le formulaire à l'état normal.
  window.addEventListener('pageshow', function (e) {
    if (e.persisted) {
      confirme = false;
      bouton.disabled = false;
      bouton.textContent = 'Vérifier et envoyer';
      maj();
    }
  });

  remettreVide('vide');
  maj();
})();
