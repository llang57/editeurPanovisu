# PanoVisu - Release Notes v3.4.23

## Important : bouton plein écran des visites

Le bouton plein écran ne fonctionnait plus dans les navigateurs actuels basés sur Chrome. Il est réparé. **Les visites déjà publiées ont ce défaut : générez-les à nouveau avec cette version, puis remplacez-les sur votre serveur.**

## Nouveau : en-tête et pied de page

Une visite peut maintenant avoir une bande au-dessus et une autre au-dessous du panorama : logo, menu, coordonnées, mentions légales ([#14](https://github.com/llang57/editeurPanovisu/discussions/14)). Réglez-les dans l'onglet *Modèle d'Interface*, rubriques **En-tête** et **Pied de page**.

* Le contenu est votre **code HTML** ou l'adresse d'une **page web**, et vous choisissez la hauteur.
* **Tester** montre la bande dans votre navigateur.
* En plein écran, les bandes disparaissent. Sur téléphone, elles sont masquées, sauf si vous cochez **Afficher sur téléphone**.
* Les images de votre code ne sont pas copiées dans la visite : indiquez leur adresse complète.
* Certains sites refusent d'être affichés dans une autre page : leur bande reste vide.

**Attention** : la version 3.4.22 et les précédentes ouvrent un projet avec bandes, mais les perdent si vous l'enregistrez.

## Corrections

* **Travail perdu** : annuler le choix d'un fichier à l'ouverture laisse maintenant votre projet ouvert. Si vous répondez « Annuler » à la question d'enregistrement, ou si vous annulez l'enregistrement, le projet n'est plus fermé.
* **Titre de la visite** : le modifier marque le projet comme modifié. PanoVisu vous propose donc de l'enregistrer avant de quitter.
* **Nouveau projet** : il ne reprend plus le titre de la visite précédente.
* **Ouverture d'un second projet** : la liste des panoramiques de l'ancien projet ne reste plus sous la nouvelle.
* **Projet marqué « modifié »** : l'astérisque n'apparaît plus dès l'ouverture.
* **Infobulles** : dans la visite, elles sont placées plus près du pointeur.

## Aide

L'aide intégrée (F1) décrit les deux nouvelles rubriques.

---

## 📅 Historique Récent

### v3.4.22
* Hotspot PDF, animation et agrandissement des hotspots enregistrés avec le projet.

### v3.4.21
* Import d'icônes personnelles, projets déplaçables avec export et import ZIP, barre d'outils et légende redessinées.

### v3.4.20
* Choix du mode souris au démarrage de la visite, légendes sous les images des hotspots HTML, correction du partage Meta.

### v3.4.18
* Correction de la fenêtre de transformation cube ↔ équirectangulaire, qui s'ouvrait tronquée.
