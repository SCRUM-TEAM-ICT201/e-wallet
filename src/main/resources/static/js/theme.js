// Chargé dans <head>, avant l'affichage : thème clair par défaut, ou le choix mémorisé.
document.documentElement.dataset.theme = 'clair';
try {
  if (localStorage.getItem('ewallet-theme') === 'sombre') document.documentElement.dataset.theme = 'sombre';
} catch (e) { /* stockage indisponible : thème clair */ }
