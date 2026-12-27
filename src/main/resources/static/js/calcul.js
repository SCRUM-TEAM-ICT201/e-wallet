// Calcul d'un transfert pour l'affichage. Aucun nombre flottant : les montants sont des
// entiers BigInt à 10 décimales, comme MoneyUtils côté serveur (échelle 10, HALF_UP).
// Le serveur reste la seule référence.
window.EWallet = (function () {
  var ECHELLE = 10, UN = 10n ** 10n;
  var DECIMALES = { XAF: 0, USD: 2, EUR: 2 };

  // "2500,50" -> BigInt ; null si le texte n'est pas un nombre positif
  function lire(texte) {
    var m = /^(\d+)(?:[.,](\d{1,10}))?$/.exec((texte || '').replace(/[\s\u00a0\u202f]/g, ''));
    return m ? BigInt(m[1]) * UN + BigInt((m[2] || '').padEnd(ECHELLE, '0')) : null;
  }
  function diviser(a, b) { return (2n * a + b) / (2n * b); }          // HALF_UP, valeurs positives
  function pourcent(a, p) { return diviser(a * p, 100n * UN); }
  function unite(devise) { return 10n ** BigInt(ECHELLE - DECIMALES[devise]); }
  function arrondir(v, devise) { return diviser(v, unite(devise)) * unite(devise); }
  function format(v, min, max) {
    var pas = 10n ** BigInt(ECHELLE - max);
    v = diviser(v, pas) * pas;
    var entier = (v / UN).toString().replace(/\B(?=(\d{3})+$)/g, '\u00a0');
    var dec = (v % UN).toString().padStart(ECHELLE, '0').slice(0, max).replace(/0+$/, '').padEnd(min, '0');
    return dec ? entier + ',' + dec : entier;
  }
  function nombre(v, devise) { return format(v, DECIMALES[devise], DECIMALES[devise]); }
  function argent(v, devise) { return nombre(v, devise) + '\u00a0' + devise; }

  // Paramètres portés par les attributs data-* du formulaire
  function parametres(form) {
    var d = form.dataset;
    return {
      taux: { XAF: UN, USD: lire(d.tauxUsd), EUR: lire(d.tauxEur) },   // 1 unité = n XAF
      pctFrais: lire(d.pctFrais), fixeXaf: lire(d.fraisFixeXaf), pctTaxe: lire(d.pctTaxe)
    };
  }
  function libelleTaux(p, src, dst) {
    if (!p.taux[src] || !p.taux[dst]) return '—';
    if (src === dst) return 'Aucune conversion';
    if (src === 'XAF') return '1 ' + dst + ' = ' + format(p.taux[dst], 0, 4) + ' XAF';
    if (dst === 'XAF') return '1 ' + src + ' = ' + format(p.taux[src], 0, 4) + ' XAF';
    return '1 ' + src + ' = ' + format(diviser(p.taux[src] * UN, p.taux[dst]), 0, 6) + ' ' + dst;
  }
  // Message d'erreur de saisie, ou chaîne vide
  function controler(p, texte, src, dst) {
    var m = lire(texte);
    if (!p.taux[src] || !p.taux[dst]) return 'Le taux de cette devise n\'est pas disponible.';
    if (texte.trim() === '') return '';
    if (m === null) return 'Saisissez un nombre, par exemple 10000.';
    if (m === 0n) return 'Saisissez un montant supérieur à zéro.';
    if (arrondir(m, src) !== m) return src === 'XAF' ? 'Le XAF ne prend pas de décimales.' : 'Deux décimales au maximum.';
    return '';
  }
  function calculer(p, m, src, dst) {
    var frais = pourcent(m, p.pctFrais) + diviser(p.fixeXaf * UN, p.taux[src]);
    var taxe = arrondir(pourcent(frais, p.pctTaxe), src), exact = frais;
    frais = arrondir(frais, src);
    return { fraisExact: exact, frais: frais, taxe: taxe, total: m + frais + taxe, converti: arrondir(diviser(m * p.taux[src], p.taux[dst]), dst) };
  }
  // Plus grand montant dont le total débité tient dans le solde (0 si impossible)
  function maximum(p, solde, src) {
    var bas = 0n, haut = solde / unite(src);
    while (bas < haut) {
      var milieu = (bas + haut + 1n) / 2n;
      if (calculer(p, milieu * unite(src), src, src).total <= solde) bas = milieu; else haut = milieu - 1n;
    }
    return bas * unite(src);
  }
  return { lire: lire, nombre: nombre, argent: argent, format: format, parametres: parametres, libelleTaux: libelleTaux, controler: controler, calculer: calculer, maximum: maximum };
})();
