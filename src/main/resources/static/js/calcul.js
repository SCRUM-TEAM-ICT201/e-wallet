
// Calcul monétaire avec BigInt : précision de 10 décimales.
// Le serveur reste la référence pour toute transaction.
window.EWallet = (function () {
  var ECHELLE = 10, UN = 10n ** 10n;
  var DECIMALES = { XAF: 0, USD: 2, EUR: 2 };

  function lire(texte) {
    var m = /^(\d+)(?:[.,](\d{1,10}))?$/.exec(
      (texte || '').replace(/[\s\u00a0\u202f]/g, '')
    );
    return m
      ? BigInt(m[1]) * UN
        + BigInt((m[2] || '').padEnd(ECHELLE, '0'))
      : null;
  }

  function diviser(a, b) {
    return (2n * a + b) / (2n * b);
  }

  function pourcent(a, p) {
    return diviser(a * p, 100n * UN);
  }

  function unite(devise) {
    return 10n ** BigInt(ECHELLE - DECIMALES[devise]);
  }

  function arrondir(v, devise) {
    return diviser(v, unite(devise)) * unite(devise);
  }

  function format(v, min, max) {
    var pas = 10n ** BigInt(ECHELLE - max);
    v = diviser(v, pas) * pas;

    var entier = (v / UN).toString()
      .replace(/\B(?=(\d{3})+$)/g, '\u00a0');

    var dec = (v % UN).toString()
      .padStart(ECHELLE, '0')
      .slice(0, max)
      .replace(/0+$/, '')
      .padEnd(min, '0');

    return dec ? entier + ',' + dec : entier;
  }

  function nombre(v, devise) {
    return format(v, DECIMALES[devise], DECIMALES[devise]);
  }

  function argent(v, devise) {
    return nombre(v, devise) + '\u00a0' + devise;
  }

  // Récupérer les taux transmis par le backend.
  function parametres(form) {
    var d = form.dataset;

    return {
      taux: {
        XAF: UN,
        USD: lire(d.usdXaf),
        EUR: lire(d.eurXaf)
      },

      conversions: {
        XAF_XAF: UN,
        USD_USD: UN,
        EUR_EUR: UN,

        XAF_USD: lire(d.xafUsd),
        XAF_EUR: lire(d.xafEur),
        USD_XAF: lire(d.usdXaf),
        USD_EUR: lire(d.usdEur),
        EUR_XAF: lire(d.eurXaf),
        EUR_USD: lire(d.eurUsd)
      },

      pctFrais: lire(d.pctFrais),
      fixeXaf: lire(d.fraisFixeXaf),
      pctTaxe: lire(d.pctTaxe)
    };
  }

  // Taux direct réellement utilisé pour la conversion.
  function tauxDirect(p, src, dst) {
    return p.conversions[src + '_' + dst];
  }

  function libelleTaux(p, src, dst) {
    if (src === dst) return 'Aucune conversion';

    var taux = tauxDirect(p, src, dst);

    if (!taux) return '—';

    if (src === 'XAF') {
      return '1 ' + dst + ' = '
        + format(diviser(UN * UN, taux), 0, 10)
        + ' XAF';
    }

    return '1 ' + src + ' = '
      + format(taux, 0, 10) + ' ' + dst;
  }

  // Validation du montant saisi.
  function controler(p, texte, src, dst) {
    var m = lire(texte);

    if (!p.taux[src] || !tauxDirect(p, src, dst)) {
      return 'Le taux de cette devise n\'est pas disponible.';
    }

    if (texte.trim() === '') return '';

    if (m === null) {
      return 'Saisissez un nombre, par exemple 10000.';
    }

    if (m === 0n) {
      return 'Saisissez un montant supérieur à zéro.';
    }

    if (arrondir(m, src) !== m) {
      return src === 'XAF'
        ? 'Le XAF ne prend pas de décimales.'
        : 'Deux décimales au maximum.';
    }

    var converti = arrondir(
      diviser(m * tauxDirect(p, src, dst), UN), dst
    );

    if (converti === 0n) {
      return 'Le montant est trop faible pour cette conversion.';
    }

    return '';
  }

  // Calcul conforme aux règles du backend.
  function calculer(p, m, src, dst) {

    var fraisProportionnels = arrondir(
      pourcent(m, p.pctFrais), src
    );

    var fraisFixes = arrondir(
      diviser(p.fixeXaf * UN, p.taux[src]), src
    );

    var frais = fraisProportionnels + fraisFixes;

    var taxe = arrondir(
      pourcent(frais, p.pctTaxe), src
    );

    var converti = arrondir(
      diviser(m * tauxDirect(p, src, dst), UN), dst
    );

    return {
      fraisProportionnels: fraisProportionnels,
      fraisFixes: fraisFixes,
      fraisExact: frais,
      frais: frais,
      taxe: taxe,
      total: m + frais + taxe,
      converti: converti
    };
  }

  // Montant maximal compatible avec le solde disponible.
  function maximum(p, solde, src) {
    if (!p.taux[src]) return 0n;

    var bas = 0n, haut = solde / unite(src);

    while (bas < haut) {
      var milieu = (bas + haut + 1n) / 2n;

      if (calculer(p, milieu * unite(src), src, src).total <= solde) {
        bas = milieu;
      } else {
        haut = milieu - 1n;
      }
    }

    return bas * unite(src);
  }

  return {
    lire: lire,
    nombre: nombre,
    argent: argent,
    format: format,
    parametres: parametres,
    tauxDirect: tauxDirect,
    libelleTaux: libelleTaux,
    controler: controler,
    calculer: calculer,
    maximum: maximum
  };
})();
