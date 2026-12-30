# PanoVisu - Release Notes v3.4.22

## Nouveau : le hotspot PDF

Un hotspot peut maintenant ouvrir un document PDF : dépliant, plan, menu, fiche ([#15](https://github.com/llang57/editeurPanovisu/discussions/15)). Dans l'onglet *Visite*, cliquez sur le panoramique, choisissez **PDF**, puis le fichier.

* **Sur ordinateur**, le PDF s'ouvre dans une fenêtre par-dessus le panoramique. Vous réglez sa position, sa largeur, la couleur du fond et son opacité.
* **Sur téléphone et tablette**, il s'ouvre dans un nouvel onglet.
* Le document est copié dans la visite : rien à envoyer séparément sur votre serveur.
* Si un fichier est introuvable, PanoVisu vous prévient et laisse ce hotspot de côté.
* L'export du projet en ZIP emporte aussi les PDF.

Dans l'onglet *Modèle d'Interface*, la nouvelle rubrique **Hotspot PDF** propose douze icônes, avec couleur, taille et animation. Vous pouvez aussi importer les vôtres.

**Attention** : la version 3.4.21 et les précédentes ne reconnaissent pas les hotspots PDF. Gardez une copie de vos projets si vous devez revenir en arrière.

## Amélioration

* **Animation et agrandissement au survol** : ces réglages du *Modèle d'Interface* sont maintenant enregistrés avec le projet, pour tous les types de hotspots. Pour les donner aux hotspots déjà créés, cliquez sur **Appliquer à tous**.

## Corrections

* **Suppression d'un hotspot HTML** : après la réouverture d'un projet, elle pouvait dérégler la numérotation des autres points.
* **Aperçu du modèle d'interface** : changer l'icône d'un hotspot laissait l'ancienne sous la nouvelle.
* **Panneau des hotspots HTML** : l'aperçu de l'icône n'apparaissait pas.

## Aide

L'aide intégrée (F1) décrit le hotspot PDF, et les captures d'écran concernées ont été refaites.

---

## 📅 Historique Récent

### v3.4.21
* Import d'icônes personnelles, projets déplaçables avec export et import ZIP, barre d'outils et légende redessinées.

### v3.4.20
* Choix du mode souris au démarrage de la visite, légendes sous les images des hotspots HTML, correction du partage Meta.

### v3.4.18
* Correction de la fenêtre de transformation cube ↔ équirectangulaire, qui s'ouvrait tronquée.
