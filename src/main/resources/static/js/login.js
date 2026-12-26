// Page de connexion : état de chargement du bouton au moment de l'envoi.
// Le formulaire est ensuite envoyé normalement à Spring Security (POST /login).
(function () {
  var form = document.querySelector('.lg-form');
  if (!form) return;
  var bouton = form.querySelector('.lg-bouton');

  form.addEventListener('submit', function () {
    // Le navigateur a déjà vérifié les champs obligatoires avant cet évènement.
    bouton.classList.add('lg-charge');
    bouton.setAttribute('aria-busy', 'true');
    bouton.disabled = true; // évite un double envoi
  });

  // Si l'utilisateur revient en arrière, on remet le bouton à son état normal.
  window.addEventListener('pageshow', function (e) {
    if (e.persisted) {
      bouton.classList.remove('lg-charge');
      bouton.removeAttribute('aria-busy');
      bouton.disabled = false;
    }
  });
})();
