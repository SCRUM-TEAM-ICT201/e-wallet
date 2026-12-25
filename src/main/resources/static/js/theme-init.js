// Appliqué AVANT l'affichage de la page (script sans "defer" dans le <head>) :
// choisit le thème pour éviter un flash. Thème par défaut : sombre.
(function () {
  var d = document.documentElement;
  d.classList.add('js');
  var theme = 'sombre';
  try {
    var choisi = localStorage.getItem('ewallet-theme');
    if (choisi === 'clair' || choisi === 'sombre') theme = choisi;
  } catch (e) { /* stockage indisponible : on garde le thème sombre */ }
  d.setAttribute('data-theme', theme);
})();
