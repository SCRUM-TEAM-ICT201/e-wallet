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
  var dernier = null;

  function texte(id, t) { $(id).textContent = t; }

  function eteindre() {
    [].forEach.call(etapes, function (li) { li.classList.remove('on', 'en-cours', 'tr-etape--alerte'); });
  }

  function remettreVide(etat) {
    dernier = null;
    tour++;
    bouton.textContent = 'Vérifier et envoyer';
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

    c.formules = {
      'f-frais': pctFrais.toString().replace('.', ',') + ' % × ' + EW.nombre(c.m, 2, 2) + ' = ' + EW.nombre(c.propo, 2, 4)
      + ' + frais fixes ' + EW.nombre(c.fixe, 2, 4) + ' ' + src + (src !== 'XAF' ? ' (' + EW.nombre(fixeXaf, 0, 2) + ' XAF)' : ''),
      'f-taxe': EW.nombre(pctTaxe, 0, 4) + ' % × ' + EW.nombre(c.frais, 2, 4) + ' (les frais)',
      'f-total': EW.nombre(c.m, 2, 2) + ' + ' + EW.nombre(c.frais, 2, 4) + ' + ' + EW.nombre(c.taxe, 2, 4),
      'f-conv': formuleConversion(c),
      'f-apres': EW.nombre(soldes[src], 2, 2) + ' − ' + EW.nombre(c.total, 2, 4)
    };
    remettreVide('ok');
    dernier = c;
    texte('taux-ligne', 'Cliquez sur « Vérifier et envoyer » pour lancer le calcul.');
  }

  // Le flux descend : chaque étape s'affiche, puis se coche.
  var tour = 0;
  function derouler(c, fin) {
    var mon = ++tour, i = 0;
    var pas = [['frais', c.frais, c.src], ['taxe', c.taxe, c.src], ['total', c.total, c.src],
               ['conv', c.converti, c.dst], ['apres', EW.arrondi2(c.apres), c.src]];
    var manque = c.total - soldes[c.src];
    bouton.disabled = true;
    bouton.textContent = 'Calcul en cours…';
    texte('taux-ligne', c.src === c.dst ? libelleTaux(c.src, c.dst) : 'Taux utilisé : ' + libelleTaux(c.src, c.dst));
    (function suivant() {
      if (mon !== tour) return;                 // la saisie a changé : on abandonne
      if (i === pas.length) {
        bouton.textContent = 'Vérifier et envoyer';
        EW.compte($('recu-grand'), c.converti, c.dst);
        if (manque > 0) {
          alerteSolde.textContent = 'Solde insuffisant : il manque ' + EW.nombre(manque, 2, 2) + ' ' + c.src + '.';
          alerteSolde.hidden = false;
          return;
        }
        bouton.disabled = false;
        return fin();
      }
      var nom = pas[i][0], li = $('etape-' + nom);
      li.classList.add('en-cours');
      texte('f-' + nom, c.formules['f-' + nom]);
      EW.compte($('v-' + nom), pas[i][1], pas[i][2]);
      setTimeout(function () {
        if (mon !== tour) return;
        li.classList.remove('en-cours');
        li.classList.add('on');
        if (nom === 'apres' && manque > 0) li.classList.add('tr-etape--alerte');
        i++;
        suivant();
      }, EW.reduit ? 0 : 900);
    })();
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
    var c = dernier;
    derouler(c, function () {
      remplirConfirmation(c);
      setTimeout(function () { if (dernier === c) dlg.showModal(); }, EW.reduit ? 0 : 500);
    });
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
