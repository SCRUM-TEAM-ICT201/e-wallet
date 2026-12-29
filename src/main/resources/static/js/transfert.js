
/**
 * Formulaire de transfert :
 * - Calcul des frais, taxes et conversions.
 * - Vérification du bénéficiaire auprès du serveur.
 * - Confirmation avant l'envoi.
 * - Conservation des animations existantes.
 */
(function () {

  var form = document.getElementById('form-transfert');
  var E = window.EWallet;

  if (!form || !E) return;

  function $(id) {
    return document.getElementById(id);
  }

  var p = E.parametres(form);
  var d = form.dataset;

  var soldes = {
    XAF: E.lire(d.soldeXaf) || 0n,
    USD: E.lire(d.soldeUsd) || 0n,
    EUR: E.lire(d.soldeEur) || 0n
  };

  var montant = $('montant');
  var source = $('deviseSource');
  var cible = $('deviseCible');
  var destinataire = $('destinataire');
  var dialogue = $('confirmation');

  var courant = null;
  var beneficiaireVerifie = null;
  var verificationEnCours = false;
  var envoiEnCours = false;
  var versionSaisie = 0;
  var erreurDestinataire = false;

  // Affichage des erreurs près des champs.
  function signaler(id, message) {
    $('e-' + id).textContent = message;
    $('e-' + id).hidden = !message;
    $(id).setAttribute('aria-invalid', !!message);

    if (id === 'destinataire') {
      erreurDestinataire = !!message;
    }
  }

  // Configuration des animations de calcul.
  var NOMS = [
    'montant',
    'frais',
    'taxe',
    'total',
    'converti',
    'apres'
  ];

  var PAS = 320;

  var niveaux = NOMS.map(function (n) {
    return document.querySelector(
      '[data-etape="' + n + '"]'
    );
  });

  var depart = NOMS.map(function (n) {
    return $('f-' + n).textContent;
  });

  var sansAnimation = matchMedia(
    '(prefers-reduced-motion: reduce)'
  );

  var minuteur = null;

  // Mise à jour du statut de l'opération.
  function statut(texte, genre) {
    $('statut').textContent = texte;

    $('statut').className =
      'statut' + (genre ? ' statut-' + genre : '');
  }

  function marquer(i, etat) {
    niveaux[i].dataset.etat = etat;
  }

  // Réinitialisation de l'affichage des calculs.
  function vider() {
    clearTimeout(minuteur);

    NOMS.forEach(function (n, i) {
      marquer(i, '');
      $('v-' + n).textContent = '—';
      $('f-' + n).textContent = depart[i];
    });

    $('v-recoit').textContent = '—';
    $('jauge').style.width = '0';
  }

  // Construction des différentes étapes du calcul.
  function etapes(m, c, src, dst) {

    var n = function (v, devise) {
      return E.nombre(v, devise);
    };

    var f = function (v) {
      return E.format(v, 0, 4);
    };

    var conversion = src === dst
      ? 'Même devise, sans conversion'
      : n(m, src) + ' × '
        + E.format(E.tauxDirect(p, src, dst), 0, 10);

    var reste = soldes[src] - c.total;

    return [
      [
        'Saisi en ' + src,
        E.argent(m, src)
      ],
      [
        n(c.fraisProportionnels, src) + ' + '
          + n(c.fraisFixes, src) + ' fixes',
        E.argent(c.frais, src)
      ],
      [
        f(p.pctTaxe) + ' % × ' + f(c.fraisExact),
        E.argent(c.taxe, src)
      ],
      [
        n(m, src) + ' + '
          + n(c.frais, src) + ' + '
          + n(c.taxe, src),
        E.argent(c.total, src)
      ],
      [
        conversion,
        E.argent(c.converti, dst)
      ],
      reste < 0n
        ? [
            'Il manque',
            E.argent(-reste, src),
            true
          ]
        : [
            n(soldes[src], src) + ' − '
              + n(c.total, src),
            E.argent(reste, src)
          ]
    ];
  }

  // Animation progressive des étapes.
  function derouler(liste, pas, fin) {

    var i = 0;

    vider();

    function suivante() {

      if (i > 0) {

        marquer(
          i - 1,
          liste[i - 1][2] ? 'refus' : 'fait'
        );

        $('v-' + NOMS[i - 1]).textContent =
          liste[i - 1][1];

        if (NOMS[i - 1] === 'converti') {
          $('v-recoit').textContent =
            liste[i - 1][1];
        }

        $('jauge').style.width =
          i / NOMS.length * 100 + '%';
      }

      if (i === NOMS.length) {
        return fin();
      }

      marquer(i, 'encours');

      $('f-' + NOMS[i]).textContent =
        liste[i][0];

      i++;

      if (pas) {
        minuteur = setTimeout(suivante, pas);
      } else {
        suivante();
      }
    }

    suivante();
  }

  // Mise à jour de l'aperçu financier.
  function actualiser(immediat) {

    var src = source.value;
    var dst = cible.value;
    var m = E.lire(montant.value);

    var erreur = E.controler(
      p,
      montant.value,
      src,
      dst
    );

    var c = null;

    courant = null;

    $('solde').textContent =
      'Disponible : ' + E.argent(soldes[src], src);

    $('maximum').hidden =
      !p.taux[src]
      || E.maximum(p, soldes[src], src) === 0n;

    $('v-taux').textContent =
      E.libelleTaux(p, src, dst);

    vider();

    if (erreur) {

      statut('Saisie à corriger', 'refuse');

    } else if (!m) {

      statut('En attente d\'un montant');

    } else {

      c = E.calculer(p, m, src, dst);

      var liste = etapes(m, c, src, dst);
      var manque = c.total > soldes[src];

      if (manque) {

        erreur = 'Solde insuffisant : il manque '
          + E.argent(c.total - soldes[src], src)
          + ', frais et taxe compris.';

      } else {

        courant = {
          montant: E.argent(m, src),
          couts: E.argent(c.frais + c.taxe, src),
          total: E.argent(c.total, src),
          converti: E.argent(c.converti, dst),
          etapes: liste
        };
      }

      var fin = function () {

        if (d.envoye) {

          statut('Envoyé', 'approuve');

        } else if (manque) {

          statut('Solde insuffisant', 'refuse');

        } else if (erreurDestinataire) {

          statut('Destinataire non valide', 'refuse');

        } else if (verificationEnCours) {

          statut('Vérification en cours', 'attente');

        } else if (beneficiaireVerifie) {

          statut('Destinataire vérifié', 'approuve');

        } else {

          statut('Calcul prêt', 'attente');
        }
      };

      if (immediat === true || sansAnimation.matches) {

        derouler(liste, 0, fin);

      } else {

        statut('Calcul en cours', 'attente');

        minuteur = setTimeout(function () {
          derouler(liste, PAS, fin);
        }, 250);
      }
    }

    signaler('montant', d.envoye ? '' : erreur);
  }

  // Toute modification invalide la vérification précédente.
  function invaliderVerification() {
    beneficiaireVerifie = null;
    versionSaisie++;
  }

  // Modification des données du transfert.
  form.addEventListener('input', function (e) {

    invaliderVerification();

    if (e.target !== destinataire) {
      actualiser();
    }
  });

  // Saisie manuelle du destinataire.
  destinataire.addEventListener('input', function () {

    signaler('destinataire', '');

    if (courant) {
      statut('Destinataire à vérifier', 'attente');
    }
  });

  // Sélection d'un destinataire récent.
  document.querySelectorAll('[data-destinataire]')
    .forEach(function (b) {

      b.addEventListener('click', function () {

        destinataire.value = b.dataset.destinataire;

        invaliderVerification();

        signaler('destinataire', '');

        if (courant) {
          statut('Destinataire à vérifier', 'attente');
        }

        montant.focus();
      });
    });

  // Utilisation du montant maximal disponible.
  $('maximum').addEventListener('click', function () {

    montant.value = E.nombre(
      E.maximum(p, soldes[source.value], source.value),
      source.value
    );

    invaliderVerification();
    actualiser();
  });

  // Vérification du bénéficiaire auprès du serveur.
  form.addEventListener('submit', async function (e) {

    e.preventDefault();

    if (verificationEnCours || envoiEnCours) return;

    var identifiant = destinataire.value.trim();

    beneficiaireVerifie = null;

    if (!identifiant) {

      signaler(
        'destinataire',
        'Indiquez à qui envoyer l\'argent.'
      );

      statut('Destinataire à renseigner', 'refuse');

      return destinataire.focus();
    }

    if (!courant && montant.value.trim() === '') {

      signaler(
        'montant',
        'Saisissez le montant à envoyer.'
      );
    }

    if (!courant) {
      return montant.focus();
    }

    verificationEnCours = true;

    var version = versionSaisie;

    var bouton = form.querySelector(
      'button[type="submit"]'
    );

    bouton.disabled = true;

    signaler('destinataire', '');
    statut('Vérification en cours', 'attente');

    try {

      // Recherche exacte du bénéficiaire dans la base.
      var url = new URL(
        '/client/api/destinataire',
        form.action
      );

      url.searchParams.set(
        'identifiant',
        identifiant
      );

      var reponse = await fetch(url, {
        method: 'GET',
        credentials: 'same-origin',
        cache: 'no-store',
        headers: {
          'Accept': 'application/json'
        }
      });

      // Détecter une session expirée ou une réponse inattendue.
      if (reponse.redirected
          || !reponse.headers.get('content-type')
            ?.includes('application/json')) {

        throw new Error('Réponse serveur inattendue');
      }

      var resultat = await reponse.json();

      // Ignorer la réponse si la saisie a été modifiée.
      if (version !== versionSaisie
          || destinataire.value.trim() !== identifiant) {

        if (courant) {
          statut('Destinataire à vérifier', 'attente');
        }

        return;
      }

      // Refuser les destinataires non autorisés.
      if (!reponse.ok) {

        signaler(
          'destinataire',
          resultat.erreur || 'Destinataire non valide.'
        );

        statut('Destinataire non valide', 'refuse');

        return destinataire.focus();
      }

      // Vérifier la présence des informations attendues.
      if (resultat.id == null
          || !resultat.nomComplet
          || resultat.identifiant !== identifiant) {

        throw new Error('Bénéficiaire non valide');
      }

      if (!courant) return;

      beneficiaireVerifie = resultat;

      signaler('destinataire', '');

      // Affichage du véritable nom du bénéficiaire.
      $('c-destinataire').textContent =
        resultat.nomComplet
        + ' (' + resultat.identifiant + ')';

      // Remplissage de la fenêtre de confirmation.
      ['montant', 'couts', 'total', 'converti']
        .forEach(function (n) {

          $('c-' + n).textContent = courant[n];
        });

      statut('Destinataire vérifié', 'approuve');

      dialogue.showModal();

    } catch (erreur) {

      if (version !== versionSaisie) return;

      beneficiaireVerifie = null;

      signaler(
        'destinataire',
        'Impossible de vérifier le destinataire. Réessayez.'
      );

      statut('Vérification impossible', 'refuse');

    } finally {

      verificationEnCours = false;
      bouton.disabled = false;
    }
  });

  // Bouton Modifier : retour au formulaire.
  $('c-modifier').addEventListener('click', function () {

    invaliderVerification();

    dialogue.close();

    statut('Destinataire à vérifier', 'attente');
  });

  // Fermeture de la confirmation avec la touche Échap.
  dialogue.addEventListener('cancel', function () {

    invaliderVerification();

    statut('Destinataire à vérifier', 'attente');
  });

  // Bouton Envoyer : confirmation du transfert.
  $('c-confirmer').addEventListener('click', function () {

    // Protection contre les doubles clics.
    if (envoiEnCours) return;

    // Vérifier que le bénéficiaire correspond à la saisie.
    if (!beneficiaireVerifie
        || beneficiaireVerifie.identifiant
          !== destinataire.value.trim()
        || !courant) {

      dialogue.close();

      signaler(
        'destinataire',
        'Veuillez vérifier à nouveau le destinataire.'
      );

      statut('Destinataire à vérifier', 'refuse');

      return;
    }

    envoiEnCours = true;

    var operation = courant;

    dialogue.close();

    form.inert = true;

    statut('Envoi en cours', 'attente');

    $('calcul').scrollIntoView({
      block: 'nearest',
      behavior: sansAnimation.matches
        ? 'auto'
        : 'smooth'
    });

    // Conservation de l'animation avant l'envoi.
    derouler(
      operation.etapes,
      sansAnimation.matches ? 0 : PAS,
      function () {

        // Normalisation du montant attendu par le serveur.
        montant.value = montant.value
          .replace(/[\s\u00a0\u202f]/g, '')
          .replace(',', '.');

        window.EWalletUI.occuper(form);

        // Soumission du formulaire au serveur.
        form.submit();
      }
    );
  });

  // Réinitialisation lors du retour sur la page.
  addEventListener('pageshow', function () {

    invaliderVerification();

    verificationEnCours = false;
    envoiEnCours = false;

    form.inert = false;

    form.querySelector(
      'button[type="submit"]'
    ).disabled = false;

    actualiser(true);
  });

})();
