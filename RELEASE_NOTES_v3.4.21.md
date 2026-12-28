# PanoVisu - Release Notes v3.4.21

## Nouveau : vos propres icônes

Vous pouvez ajouter vos icônes à celles fournies ([#13](https://github.com/llang57/editeurPanovisu/discussions/13)). Dans l'onglet *Modèle d'Interface*, le bouton **Importer...** est présent dans quatre rubriques :

* **Hotspot Panoramique**, **Hotspot Photo** et **Hotspot HTML** : images PNG ou GIF ;
* **Boussole** : images PNG.

Une icône importée reste disponible dans tous vos projets. À l'enregistrement, une copie est placée dans le dossier `icones`, à côté du fichier du projet.

## Nouveau : des projets que l'on peut déplacer

Un projet peut maintenant changer de dossier, de disque ou d'ordinateur ([#19](https://github.com/llang57/editeurPanovisu/discussions/19)) :

* **Exporter le projet (ZIP)...**, dans le menu *Projets*, réunit dans un seul fichier le projet et toutes les images qu'il utilise, où qu'elles soient rangées. Votre projet n'est pas modifié.
* **Importer un projet (ZIP)...** recrée le projet dans un nouveau dossier et l'ouvre aussitôt.
* Un projet déplacé avec ses images les retrouve à l'ouverture, même s'il a été créé avec une version précédente.
* S'il manque des fichiers, un seul message en donne la liste.

**Attention** : un projet enregistré avec la version 3.4.21 ne retrouvera pas ses images dans la version 3.4.20 ou une version antérieure. Gardez une copie de vos projets si vous devez revenir en arrière.

## Interface

* **Barre d'outils** : les icônes ont été redessinées, à la même taille et régulièrement espacées.
* **Légende** : sous le panoramique, elle tient maintenant sur deux lignes et n'est plus coupée en bas de la fenêtre.

## Corrections

* **Couleurs des hotspots** : après la réouverture d'un projet, les couleurs personnalisées pouvaient disparaître de la visite générée.
* **Choix du panoramique** : le haut de la fenêtre était coupé.
* **À propos** : le bouton *Ok* touchait le bord de la fenêtre.
* **Menus** : « Enregister » est devenu « Enregistrer ».

## Aide

L'aide intégrée (F1) décrit ces nouveautés, et les captures d'écran concernées ont été refaites.

## Visites déjà publiées

Si une visite en ligne a perdu les couleurs de ses hotspots, ouvrez son projet, générez-la de nouveau et remplacez les fichiers sur votre serveur.

---

## 📅 Historique Récent

### v3.4.20
* Choix du mode souris au démarrage de la visite, légendes sous les images des hotspots HTML, correction du partage Meta.

### v3.4.18
* Correction de la fenêtre de transformation cube ↔ équirectangulaire, qui s'ouvrait tronquée.

### v3.4.16
* Correction des descriptions vides avec les modèles d'IA récents ; catalogues de modèles à jour.
