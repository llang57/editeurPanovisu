# Import d'icônes personnalisées — conception courte

Origine : discussion GitHub #13 (PhotoDidacte). Approuvé le 2026-12-28.

## Intention

Permettre d'importer ses propres icônes de hotspots (panoramique, photo, HTML) et de boussole depuis
l'onglet *Modèle d'Interface*, au lieu de les copier à la main dans le dossier `theme/` de l'application.

## Objectifs / non-objectifs

- Objectif : l'icône importée est proposée dans tous les projets et suit le projet sur un autre poste.
- Objectif : un projet dont une icône manque s'ouvre quand même, avec l'icône par défaut et un avertissement.
- Objectif : l'icône choisie pour un seul hotspot survit à la réouverture du projet.
- Non-objectif : supprimer ou renommer une icône importée, format SVG, icônes du bouton de masquage et
  de la barre de navigation.
- Anti-objectif : modifier le format `.pvu`, qui continue de n'enregistrer que des noms de fichiers.

## Approches

1. **Copier dans `theme/`** — écarté : l'icône ne suit pas le projet.
2. **Inclure l'image dans le `.pvu`** — écarté : le fichier grossit et change de format.
3. **Bibliothèque de l'utilisateur + copie à côté du projet** — retenu.

## Conception

- **Bibliothèque** : `<dossier utilisateur>/.panovisu/icones/{hotspots,photos,html,boussoles}/`. Elle est hors
  du dossier d'installation, donc conservée lors d'une mise à jour.
- **Nom** : nom d'origine sans accent ni ponctuation (`:` et `;` sont des séparateurs du `.pvu`), suivi des
  8 premiers caractères du SHA-256 du fichier : `etoile-1a2b3c4d.png`. Deux images homonymes ne se
  remplacent pas ; la même image importée deux fois ne crée pas de doublon.
- **Formats** : PNG, et GIF pour les hotspots. Le format est lu dans le contenu, pas dans l'extension. Un PNG
  dont le grand côté dépasse 256 px (hotspot) ou 512 px (boussole) est réduit. Un GIF n'est pas réduit.
- **Recherche** : `theme/`, puis la bibliothèque. Un nom contenant `/`, `\` ou `:` est refusé : il vient d'un
  `.pvu` qui peut avoir été reçu d'un tiers.
- **Projet** : à l'enregistrement, les icônes importées *utilisées* sont copiées dans `icones/`, à côté du
  `.pvu`. À l'ouverture, celles qui manquent rejoignent la bibliothèque, avant l'analyse du projet.
- **Interface** : un bouton « Importer… » dans les rubriques Hotspot Panoramique, Photo, HTML et Boussole.
  L'icône importée est ajoutée à la liste et sélectionnée ; le projet est marqué modifié. En cas de fichier
  refusé, un message s'affiche et rien ne change.
- **Icône d'un seul hotspot** : un fichier choisi hors de `theme/` passe par le même import.
- **Icône introuvable** : l'icône par défaut du type est affichée et un seul message liste les noms manquants
  à la fin de l'ouverture.
- **Export** : l'image de boussole utilisée est copiée dans la visite. Aujourd'hui, seules celles de
  `panovisu/images/boussoles` le sont, et une boussole personnalisée manque dans la visite publiée.
- **i18n** : libellés dans les 6 bundles. **Aide** : rubriques Hotspots et Boussole.

## Erreurs

- L'échec de la copie des icônes n'empêche pas l'enregistrement du `.pvu` : il est signalé après.
- L'échec de la récupération à l'ouverture est journalisé ; l'avertissement d'icône manquante prend le relais.

## Tests

`BibliothequeIcones` et le choix du nom sont testés sans interface graphique ; la grille et la relecture du
modèle, avec JavaFX, sont ignorées sans affichage. L'import, la réouverture sur un poste sans bibliothèque et
la visite générée sont vérifiés dans l'application.
