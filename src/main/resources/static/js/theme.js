// Chargé dans <head>, avant l'affichage : applique le thème choisi sans clignotement.
try {
  var choix = localStorage.getItem('ewallet-theme');
  if (choix === 'clair' || choix === 'sombre') document.documentElement.dataset.theme = choix;
} catch (e) { /* stockage indisponible : thème du système */ }
