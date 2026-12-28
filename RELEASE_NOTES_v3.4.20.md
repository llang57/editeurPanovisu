# PanoVisu - Release Notes v3.4.20

## Nouveau : choisir le mode souris au démarrage de la visite

Vous décidez maintenant comment la souris déplace la vue à l'ouverture de la visite ([#20](https://github.com/llang57/editeurPanovisu/discussions/20)) :

* **Classique** : maintenez le clic et éloignez la souris du point de départ. Plus elle s'éloigne, plus la vue tourne vite, et la rotation continue tant que le bouton reste enfoncé.
* **StreetView** : maintenez le clic pour « attraper » l'image, qui suit exactement le geste et s'arrête avec lui.

Le réglage **Mode souris au démarrage** se trouve dans l'onglet *Modèle d'Interface*, dans les rubriques des deux barres de navigation. Il reste modifiable même si la barre est masquée.

Le visiteur peut toujours changer de mode avec le bouton *Mode Souris*, et son choix est conservé d'un panoramique à l'autre. Sur écran tactile, la visite démarre toujours en mode StreetView.

## Nouveau : une légende sous les images des hotspots HTML

Dans l'éditeur HTML interne, chaque image peut recevoir une légende facultative, par exemple un titre ou « © auteur » ([#18](https://github.com/llang57/editeurPanovisu/discussions/18)). Elle s'affiche sous l'image, suit sa position et se corrige directement dans l'éditeur. L'ancre ⚓ supprime l'image avec sa légende.

## Corrections

* **Partage Meta** : le bouton n'apparaissait pas dans la visite, et le partage perdait l'adresse de celle-ci. Les deux sont corrigés.
* **Raccourci Ctrl+A** : il servait à la fois à ajouter des panoramiques et à quitter l'application. Il ajoute désormais des panoramiques ; pour quitter, utilisez **Ctrl+Q**.

## Descriptions par IA

Le catalogue des modèles en ligne est à jour, avec des prix vérifiés auprès d'OpenRouter : Claude Sonnet 5.6, Claude Opus 5.6, Claude Haiku 5.5, GPT-6 Luna et Mistral 5 Flash remplacent les versions précédentes.

## Aide

L'aide intégrée (F1) a été réécrite et ses captures d'écran refaites d'après la version 3.4.

## Visites déjà publiées

Le mode souris, les légendes et la correction du partage Meta concernent la visite générée. Pour en profiter dans une visite déjà en ligne, ouvrez son projet, générez-la de nouveau et remplacez les fichiers sur votre serveur.

---

## 📅 Historique Récent

### v3.4.18
* Correction de la fenêtre de transformation cube ↔ équirectangulaire, qui s'ouvrait tronquée.

### v3.4.16
* Correction des descriptions vides avec les modèles d'IA récents ; catalogues de modèles à jour.

### v3.4.14
* Fiabilité de la génération par IA : catalogues enfin livrés, génération locale réparée.
