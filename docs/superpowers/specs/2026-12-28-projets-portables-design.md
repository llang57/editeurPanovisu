# Projets déplaçables, export et import — conception courte

Origine : discussion GitHub #19 (Jorge). Approuvé le 2026-12-28.

## Intention

Déplacer un projet, ou le passer à un autre poste, sans corriger les chemins du `.pvu` à la main.

## Objectifs / non-objectifs

- Objectif : un projet dont les fichiers sont rangés dans son dossier peut être déplacé avec ce dossier.
- Objectif : un projet dont les fichiers sont dispersés peut être réuni dans un ZIP, puis rouvert ailleurs.
- Objectif : les projets existants s'ouvrent comme avant.
- Non-objectif : copier des images lors d'un enregistrement normal ; modèles d'interface `.tpl` ; ZIP de la
  visite publiée, qui existe déjà.
- Anti-objectif : modifier le projet d'origine lors d'un export, ou écraser un dossier lors d'un import.

## Approches

1. **ZIP seul** — écarté : déplacer un simple dossier casserait toujours le projet.
2. **Copier les images à chaque enregistrement** — écarté : les panoramiques sont lourds.
3. **Chemins relatifs, plus un export et un import ZIP** — retenu.

## Conception

- **Un seul point de conversion** : les chemins sont convertis dans le texte du projet, juste avant son écriture
  et juste avant son analyse. En mémoire, l'éditeur continue de travailler avec des chemins absolus.
- **Chemins concernés** : panoramiques, photos des hotspots, images de diaporama, plans, images de fond, images des
  fenêtres d'information et d'aide, barre personnalisée, images des pages HTML (`imagePath` et attribut `src`
  du texte, qui doivent rester identiques).
- **Enregistrement** : un fichier situé dans le dossier du projet ou l'un de ses sous-dossiers est écrit en relatif, avec `/`.
  Les autres gardent leur chemin absolu. « Enregistrer sous » applique la règle au nouveau dossier.
- **Ouverture** : un chemin relatif part du dossier du projet. Un chemin absolu qui n'existe plus est cherché dans
  ce dossier en suivant la fin du chemin, la plus longue d'abord : `C:\ancien\panos\salon.jpg` donne
  `panos/salon.jpg`, puis `salon.jpg`.
- **Fichiers introuvables** : un seul message à l'ouverture, avec les icônes manquantes. Au-delà de 15 noms, la
  liste est abrégée.
- **Export** : le ZIP contient le `.pvu`, `panos/`, `images/`, `barre/` et `icones/`. Il reprend le projet tel qu'il
  est à l'écran, même non enregistré. Les fichiers absents sont listés avant de continuer ou d'annuler. Un ZIP
  existant n'est remplacé qu'une fois le nouveau complet.
- **Fichiers compagnons** : l'éditeur lit certains fichiers sans les citer dans le projet. L'export les ajoute : les six
  faces d'un cube (`_f _b _u _d _r _l`), la vignette `…Vignette.jpg` d'un panoramique, le `.shp` de la barre.
- **Homonymes** : deux fichiers différents de même nom vont dans des sous-dossiers distincts (`images/`, `images/2/`).
  Ils ne sont pas renommés, car d'autres champs du projet citent aussi leur nom.
- **Import** : le ZIP est extrait dans un nouveau sous-dossier à son nom (`-2` s'il existe), puis le projet est
  ouvert. Sont refusés : un ZIP sans `.pvu` ou avec plusieurs, un chemin qui sort du dossier, un dossier de
  destination contenant `[ ] ; # = | < >`, séparateurs du format. Un import interrompu ne laisse rien.

## Conséquences et limites

- Un projet enregistré avec des chemins relatifs ne retrouve pas ses images dans la version 3.4.20 ou une version
  antérieure. À signaler dans les notes de version.
- Le ZIP contient les images d'origine : il peut être volumineux.
- Comme aujourd'hui, un `;` ou un crochet dans le nom d'une photo, d'un plan ou d'une image de diaporama empêche de relire
  ce champ. Seuls les panoramiques encodent ces caractères.
- Si l'utilisateur importe un projet puis annule à la question sur le projet en cours, le projet importé reste sur le disque.

## Tests

Tests sans affichage pour la conversion (chaque type de chemin, aller-retour, projet déplacé, introuvables) et pour
le ZIP (aller-retour complet, cube, homonymes, archives refusées, échec sans perte). Vérification manuelle : ouvrir un
ancien projet, déplacer un dossier, exporter, importer, générer la visite.
