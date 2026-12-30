# Hotspot PDF — conception

Demande : [discussion #15](https://github.com/llang57/editeurPanovisu/discussions/15). Conception approuvée le 2026-12-30.

## Objectif

Placer dans une visite un hotspot qui ouvre un fichier PDF, avec sa propre rubrique de réglages dans *Modèle d'Interface*.

## Dans la visite

| Appareil | Au clic |
|---|---|
| PC (souris) | fenêtre par-dessus le panoramique, à gauche, au centre ou à droite, avec la croix de fermeture |
| Téléphone, tablette | nouvel onglet ; la visite reste ouverte derrière |
| PC dont le navigateur n'affiche pas les PDF | nouvel onglet |

Un PC à écran tactile utilisé avec une souris compte comme un PC. La fenêtre est celle du hotspot HTML.

## Dans l'éditeur

**Onglet *Visite*.** « PDF » s'ajoute au menu du clic, après « HTML ». Une boîte demande le fichier, le texte, la position, la largeur, la couleur de fond et l'opacité. Le texte vide reprend le nom du fichier. On ne peut pas valider sans fichier. Le hotspot a un point rouge à bord blanc, une ligne dans la légende et un panneau « Hotspot PDF ».

**Onglet *Modèle d'Interface*.** Une rubrique « Hotspot PDF », après « Hotspot HTML », copie les trois autres : grille d'icônes, « Importer... » (PNG, GIF), couleur, taille, type d'animation, agrandissement au survol, « Appliquer à tous », aperçu. Douze icônes originales sont fournies (`2026-12-30-icones-pdf/`, sources SVG et PNG 256 px). Par défaut : `pdf1.png`, rouge `#c62828`, 25 px.

« Appliquer à tous » de la rubrique HTML ne touche pas les hotspots PDF, et inversement.

La couleur s'applique à toute l'icône, comme ailleurs ; le noir, le blanc et le gris ne changent pas.

## Choix technique

Un hotspot PDF est un `HotspotHTML` dont `strFichierPDF` n'est pas vide (`isPDF()`). Il reste dans la même liste : placement, déplacement, suppression et numérotation des points fonctionnent sans nouveau code. Seuls changent l'icône, la couleur du point, les libellés, la boîte d'édition et l'export.

Écarté : une quatrième liste dans `Panoramique`, qui doublerait tout le code des points pour le même résultat.

## Projet

- `.pvu` : champ `fichierPDF`, en dernier dans `[hotspotHTML==>…]`, encodé comme le chemin des panoramiques. `lienExterieur` vaut `true`, donc aucun bloc `[pageHTML=>…]` n'est écrit.
- Le chemin est relatif sur disque, suit l'export et l'import ZIP (dossier `pdf/`), et figure dans le message des fichiers introuvables.
- Modèle d'interface : `couleurHotspotsPDF`, `tailleHotspotsPDF`, `styleHotspotPDF`. Absents d'un ancien projet ou modèle : valeurs par défaut.
- Les anciens projets s'ouvrent comme avant. La 3.4.21 et les versions antérieures ouvrent un projet avec PDF, mais ce hotspot y devient un lien vide.

## Visite générée

- Le PDF est copié dans `pdf/`, sous un nom en lettres sans accent, chiffres, tirets et points. Le même fichier utilisé deux fois n'est copié qu'une fois ; deux fichiers différents de même nom reçoivent des noms différents.
- Un PDF absent du disque : son hotspot n'est pas publié et un message le signale à la fin.
- Descripteur : `<point type="pdf" url="pdf/nom.pdf" …>`.

## Vérifications

- Tests : relecture du projet, projet déplacé, ZIP, noms des fichiers copiés, valeurs par défaut du modèle, « Appliquer à tous » séparés.
- Navigateur : PC, téléphone simulé, navigateur sans lecteur PDF.
- À faire par le mainteneur : un vrai téléphone.

## Hors périmètre

Lecteur PDF intégré à la visite, choix de la page d'ouverture, PDF en ligne (le lien externe du hotspot HTML le permet déjà).
