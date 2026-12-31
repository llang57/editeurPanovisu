# Aide Panovisu

## Table des matières

- [Premiers pas](#premiers-pas)
- [Les Menus](#les-menus)
  - [Menu Projets](#menu-projets)
  - [Menu Panoramiques](#menu-panoramiques)
  - [Menu Modèles](#menu-modèles)
  - [Menu Outils](#menu-outils)
  - [Menu Aide](#menu-aide)
  - [La barre d'icônes](#la-barre-dicônes)
- [L'éditeur de visite](#léditeur-de-visite)
- [L'éditeur d'interface](#léditeur-dinterface)
- [Les Outils](#les-outils-1)
- [L'éditeur de plan](#léditeur-de-plan)

---

## Premiers pas ou comment réaliser une visite en 5 minutes

**N'oubliez pas de sauvegarder votre projet régulièrement.**

### Dans l'onglet visite

1. **Charger les panoramiques** : menu Visite, *Ajouter Panoramiques*, ou **Ctrl+A** (**Cmd+A** sur Mac).

   ![Menu Visite](images/menuPanoramiques.jpg)

2. **Donner un titre à la visite et choisir l'ordre des panoramiques** dans la rubrique *Paramètres Visite*. Les panoramiques se réordonnent par glisser-déposer.

   ![Rubrique Paramètres Visite : titre de la visite et ordre des panoramiques](images/editeurVisiteEntree.jpg)

3. **Donner un titre à chaque panoramique** dans la rubrique *Paramètres du panoramique*.

   ![Rubrique Paramètres du panoramique : titre et limites de vue](images/editeurVisiteChoixPano.jpg)

4. **Créer les liaisons entre les panoramiques :**

   - **Clic gauche** dans l'image, à l'emplacement voulu : une liste propose le type de hotspot. Choisissez *Panoramique*.

     ![Liste des types de hotspots ouverte sur le panoramique](images/typeHotspot.jpg)

   - Choisissez le panoramique d'arrivée, puis tournez la vue pour régler la direction du regard à l'arrivée, et validez.

     ![Choix du panoramique d'arrivée et de la vue](images/editeurVisiteChoixVue.jpg)

   - Le texte du lien reprend le titre du panoramique choisi. Vous pouvez le modifier dans la rubrique *Hotspots*.

     ![Hotspot vers un panoramique dans la rubrique Hotspots](images/editeurVisiteHS.jpg)

   - En cas d'erreur, **Ctrl+clic gauche** (**Cmd+clic gauche** sur Mac) sur le point le supprime.

5. Pour chaque panoramique, choisissez le **point de vue d'entrée** par un **clic droit** : c'est la direction du regard au chargement. Le centre de l'image est choisi par défaut.

6. Si vous comptez utiliser la boussole, indiquez la **position du nord** par **Shift+clic droit**.

La légende sous l'image rappelle ces gestes et les repères :

- la ligne rouge marque le nord ;
- la croix violette marque le point de vue d'entrée ;
- les points jaunes mènent à un autre panoramique, les points bleus à une image, les points verts à un contenu HTML, les points rouges à un document PDF.

![Panoramique avec quatre hotspots, la ligne du nord et la légende](images/editeurVisitechoix.jpg)

### Dans l'onglet Modèle d'interface

![Éditeur d'interface : aperçu de la visite à gauche, rubriques de réglage à droite](images/editeurInterface.jpg)

1. **Choisissez la couleur générale** dans *Propriétés Générales*. Chaque élément peut ensuite recevoir sa propre couleur.
2. **Réglez le titre** : police, taille, couleurs, position.
3. **Réglez la barre de navigation** : style, couleur, position, boutons affichés.
4. **Choisissez l'apparence des hotspots** : icône, couleur, taille, animation.
5. **Ajoutez les éléments utiles** : boussole, carte, plan, vignettes, partage, bouton de masquage.

Chaque rubrique est détaillée dans la partie *L'éditeur d'interface*, plus bas. Pour réutiliser vos réglages dans une autre visite, enregistrez-les avec le menu *Modèles*.

### Génération de la visite

Enregistrez votre projet, puis choisissez *Générer la Visite* dans le menu Visite (**Ctrl+V**, **Cmd+V** sur Mac). PanoVisu demande le dossier où écrire la visite.

La visite s'ouvre ensuite dans votre navigateur, à une adresse locale servie par PanoVisu : gardez l'application ouverte pendant que vous la consultez.

![Visite générée, ouverte dans le navigateur](images/visiteNavigateur.jpg)

---

## Les Menus

![Barre de menus et barre d'icônes](images/menu.jpg)

Sur Mac, la touche **Cmd** remplace **Ctrl** dans tous les raccourcis.

### Menu Projets

![Menu Projets](images/menuProjet.jpg)

Ce menu gère les fichiers de projet (`.pvu`). Un projet contient toute la configuration de la visite : panoramiques, hotspots et réglages d'interface.

- **Nouveau Projet** (Ctrl+N) : crée un projet vierge.
- **Ouvrir un Projet** (Ctrl+O) : ouvre un fichier `.pvu`.
- **Enregistrer le Projet** (Ctrl+S) : enregistre les modifications en cours.
- **Enregistrer le Projet Sous...** (Ctrl+Shift+S) : enregistre sous un autre nom ou à un autre endroit, pratique pour créer une variante.
- **Exporter le projet (ZIP)...** : réunit dans un seul fichier le projet et toutes les images qu'il utilise, où qu'elles soient rangées. Votre projet n'est pas modifié. Ne le confondez pas avec le ZIP de la visite, qui sert à la publier.
- **Importer un projet (ZIP)...** : choisissez le ZIP, puis un dossier. Le projet est placé dans un nouveau sous-dossier et s'ouvre aussitôt.
- **Projets récents** : rouvre l'un des dix derniers projets.
- **Quitter l'application** (Ctrl+Q) : ferme PanoVisu.

**Déplacer un projet.** Rangez vos images dans le dossier du projet, ou dans ses sous-dossiers : vous pourrez déplacer le dossier entier sans rien corriger. Les images rangées ailleurs restent à leur place et sont retrouvées par leur chemin complet. Si des fichiers manquent à l'ouverture, PanoVisu en affiche la liste. Un projet enregistré ainsi ne retrouve pas ses images dans la version 3.4.20 ou une version antérieure.

### Menu Affichage

![Menu Affichage](images/menuAffichage.jpg)

- **Visite** (Ctrl+1), **Modèle d'Interface** (Ctrl+2) et **Plan de la visite** (Ctrl+3) : affichent l'onglet correspondant. L'onglet du plan reste grisé tant qu'aucun plan n'a été ajouté.
- **Afficher/Masquer la loupe** (Ctrl+L) : agrandit la zone sous le pointeur, pour placer un hotspot avec précision.
- **Préférences** : ouvre les réglages de l'application.
- **Changer le thème...** (Ctrl+T) : change l'apparence de l'éditeur.
- **Configuration des modèles IA...** (Ctrl+M) : choisit les modèles qui rédigent les descriptions.

#### Préférences

![Fenêtre Préférences : langue, répertoire initial, clés API et modèles IA](images/preferences.jpg)

- **Choix de la langue** de l'application.
- **Répertoire initial** : dossier proposé à l'ouverture des fichiers.
- **Clés API** : LocationIQ pour la recherche d'adresses, Hugging Face et OpenRouter pour l'intelligence artificielle. Elles sont enregistrées dans le fichier `api-keys.properties`.
- **Modèles IA pour descriptions** : le modèle OpenRouter utilisé en priorité, et le modèle Ollama utilisé à défaut.
- **Accélération GPU (OpenCL)** : confie les transformations d'images à la carte graphique, si elle est compatible.

**Attention** : les clés API s'affichent en clair dans cette fenêtre. Masquez-les avant de partager une capture d'écran.

#### Thème de l'application

![Fenêtre de choix du thème, avec les thèmes clairs et sombres](images/theme.jpg)

Le thème change l'apparence de l'éditeur, en clair ou en sombre. Il ne modifie pas vos visites, dont les couleurs se règlent dans l'onglet *Modèle d'Interface*.

#### Configuration des modèles IA

![Fenêtre de configuration des modèles IA](images/modelesIA.jpg)

Un onglet liste les modèles en ligne d'OpenRouter, avec leur ordre de priorité, leur prix et leur disponibilité. L'autre liste les modèles installés sur votre ordinateur avec Ollama. Les boutons *Ajouter* et *Supprimer* modifient la liste, et *Vérifier maintenant* contrôle quels modèles répondent.

### Menu Visite

![Menu Visite](images/menuPanoramiques.jpg)

#### Ajouter Panoramiques (Ctrl+A)

Ajoute un ou plusieurs panoramiques au projet. Les formats acceptés sont JPG, BMP et TIFF, en équirectangulaire ou en six faces de cube (`_f`, `_b`, `_u`, `_d`, `_r`, `_l`). Maintenez **Ctrl** enfoncé pour sélectionner plusieurs fichiers.

#### Ajouter Plan (Ctrl+P)

Ajoute une image de plan, sur laquelle vous indiquez la position de chaque panoramique. Cette commande devient disponible quand *Affiche le plan* est coché dans la rubrique *Plan* de l'onglet *Modèle d'Interface*.

#### Générer la Visite (Ctrl+V)

Écrit la visite complète dans le dossier de votre choix : panoramiques en plusieurs résolutions, pages HTML, scripts et images. Ce dossier est autonome : copiez-le sur un serveur web pour publier la visite.

#### Créer archive ZIP de la visite (Ctrl+Z)

Rassemble la visite dans un seul fichier `.zip`, plus simple à envoyer ou à téléverser.

### Menu Modèles

![Menu Modèles](images/menuModeles.jpg)

Un modèle garde l'apparence d'une visite pour la réutiliser dans une autre. Les visites d'un même musée peuvent ainsi partager le même style.

- **Charger le modèle** : remplace les réglages de l'onglet *Modèle d'Interface* par ceux d'un fichier `.tpl`.
- **Enregistrer le modèle** : enregistre les réglages actuels dans un fichier `.tpl`.

**Le modèle sauvegarde** :

- ✅ Tous les paramètres de l'onglet Modèle d'Interface
- ✅ Les couleurs et styles personnalisés
- ✅ Les positions des éléments
- ❌ Pas les panoramiques ni les hotspots, propres à chaque visite

### Menu Outils/Transformations

![Menu Outils/Transformations](images/menuOutils.jpg)

- **Equi > Faces de Cube** et **Faces de Cube > Equi** : convertissent un panoramique d'un format à l'autre.
- **Editer/Créer une barre de navigation** (Ctrl+B) : prépare une barre à vos couleurs.
- **Editer/Créer un diaporama** (Ctrl+D) : prépare une suite d'images à ouvrir depuis un hotspot.
- **Redimensionner/Compresser les images** : allège un lot d'images.
- **Convertir au ratio 2:1** : complète un panoramique qui ne couvre pas toute la sphère.

Ces outils sont décrits dans la partie *Les Outils*.

### Menu Aide

![Menu Aide](images/menuAide.jpg)

- **Documentation** (F1) : ouvre la documentation, avec un choix entre plusieurs documents, dont l'installation d'Ollama.
- **A Propos** : affiche la version et les informations sur le logiciel.

### La barre d'icônes

![Barre d'icônes](images/barreBoutons.jpg)

Elle reprend les commandes les plus utilisées, de gauche à droite :

1. Nouveau projet
2. Ouvrir un projet
3. Enregistrer le projet
4. Ajouter des panoramiques
5. Ajouter un plan
6. Générer la visite
7. Créer l'archive ZIP de la visite
8. Redimensionner ou compresser des images
9. Convertir au ratio 2:1
10. Équirectangulaire vers faces de cube
11. Faces de cube vers équirectangulaire

Survolez un bouton pour afficher sa fonction. Une icône grisée n'est pas disponible dans l'état actuel du projet.

---

## L'éditeur de visite

![Onglet Visite : le panoramique à gauche, les rubriques à droite](images/editeurVisite.jpg)

L'onglet *Visite* montre le panoramique en cours et, à droite, les rubriques qui le règlent. Le volet *Vignettes*, sur le bord gauche, permet de passer d'un panoramique à l'autre.

### Les gestes sur le panoramique

- **Clic gauche** : ajoute un hotspot, ou modifie celui qui se trouve sous le pointeur.
- **Ctrl+clic gauche** : supprime un hotspot.
- **Clic droit** : fixe le point de vue d'entrée.
- **Shift+clic droit** : fixe la position du nord.

La longitude et la latitude du pointeur s'affichent au-dessus de l'image.

### Les rubriques de réglage

![Les sept rubriques de l'onglet Visite](images/editeurVisiteOutils.jpg)

Cliquez sur une rubrique pour l'ouvrir ou la fermer.

#### Paramètres Visite

![Titre de la visite, intro petite planète et ordre des panoramiques](images/editeurVisiteEntree.jpg)

- **Titre de la visite** : il apparaît dans l'onglet du navigateur et peut s'afficher dans la barre de titre.
- **Intro petite planète** : la visite s'ouvre sur une vue en petite planète.
- **Ordre des panoramiques** : glissez-déposez les vignettes pour changer l'ordre.

#### Autorotation / Visite Automatique

![Réglages de l'autorotation et de la visite automatique](images/visiteAuto.jpg)

- **Autorotation au démarrage** : le panoramique tourne seul, à la vitesse choisie en secondes par tour.
- **Visite automatique** : la visite passe d'elle-même d'un panoramique au suivant. Réglez le délai avant le départ et le moment du changement.

La visite automatique convient à un écran d'accueil ou à un salon. L'activer rend disponible la rubrique *Bouton visite automatique* de l'onglet *Modèle d'Interface*.

#### Paramètres du panoramique

![Titre du panoramique, remplacement, suppression et limites de vue](images/editeurVisiteChoixPano.jpg)

- **Titre du panoramique** : affiché dans la visite, dans les vignettes et sur les liens.
- **Change le panoramique** : remplace l'image. **Supprime le panoramique** : le retire du projet.
- **Blocage Nadir** et **Blocage Zenith** : limitent le regard vers le bas et vers le haut, par exemple pour cacher un trépied.
- **min. hFOV** et **max. hFOV** : bornent le zoom.
- **Appliquer à tous les panos** : recopie ces limites sur toute la visite.

#### Description IA

![Zone de description et bouton de génération par IA](images/generationIA.jpg)

La description se saisit à la main ou se fait rédiger par une intelligence artificielle :

1. Donnez un titre à la visite et au panoramique, et géolocalisez-le si possible : le texte sera plus précis.
2. Cliquez sur **Générer description IA**.
3. Relisez et corrigez le résultat. L'IA peut se tromper sur les noms, les dates et les lieux.

Le bouton **Mode IA** choisit entre un service en ligne et votre ordinateur. Le mode en ligne passe par OpenRouter et demande une clé API ; selon le modèle, il peut être payant. Avec Ollama, le texte est rédigé sur votre ordinateur.

Pour montrer cette description aux visiteurs, cochez l'option de la rubrique *Description* dans l'onglet *Modèle d'Interface*.

#### Géolocalisation

Saisissez la latitude et la longitude, ou cliquez sur **Géolocalisation** pour choisir le lieu sur une carte.

![Choix du lieu sur la carte, avec la recherche d'adresse](images/geolocalisation.jpg)

- Cherchez une adresse, ou déplacez la carte jusqu'au lieu de prise de vue.
- Passez de la carte OpenStreetMap à la vue satellite pour viser plus juste.
- Cliquez sur **Valider position** pour enregistrer le point.

La connexion à Internet est nécessaire. Ces coordonnées servent à la carte de la visite et à la description par IA.

#### Visualiseur panoramique

![Visualiseur panoramique : aperçu de la vue avec longitude, latitude et champ](images/visualiseur.jpg)

Il montre le panoramique tel que le visiteur le verra. Tournez la vue à la souris ; la longitude, la latitude et le champ de vision s'affichent au-dessus, et les boutons placés dessous agissent sur la vue affichée.

#### Hotspots

La rubrique liste les hotspots du panoramique en cours, dans l'ordre de leur création.

### Les types de hotspots

![Liste des types de hotspots ouverte sur le panoramique](images/typeHotspot.jpg)

La liste ne propose *Panoramique* que si la visite en contient plusieurs, et *Diaporama* que si vous en avez créé un.

#### Hotspot Panoramique

![Hotspot vers un panoramique : destination et texte](images/editeurVisiteHS.jpg)

Il mène à un autre panoramique. Réglez la destination et le texte affiché au survol.

#### Hotspot Image

Il ouvre une photo par-dessus le panoramique : détail, document ou vue ancienne.

#### Hotspot Diaporama

Il lance un diaporama préparé avec l'outil *Editer/Créer un diaporama*.

#### Hotspot HTML

![Éditeur du hotspot HTML : lien externe ou texte mis en forme](images/editeurHtml.jpg)

Il ouvre une page. Deux choix sont possibles :

- **Lien externe** : l'adresse d'une page existante.
- **Editeur HTML Interne** : un texte que vous mettez en forme dans PanoVisu, avec images et liens. Le bouton *Code HTML* donne accès au code.
  - Chaque image peut recevoir une **légende** facultative, par exemple un titre ou « © auteur ». Elle s'affiche sous l'image, suit sa position et se corrige directement dans l'éditeur. L'ancre ⚓ supprime l'image avec sa légende.

Réglez aussi la position du panneau, sa largeur, son opacité, ses couleurs et le thème de la page.

#### Hotspot PDF

![Boîte du hotspot PDF : fichier, texte, position, largeur, fond](images/hotspotPdf.jpg)

Il ouvre un document : dépliant, plan, menu, fiche. Choisissez le fichier avec **Parcourir...** ; le texte affiché au survol reprend son nom, et vous pouvez le modifier.

- **Sur ordinateur**, le PDF s'ouvre dans une fenêtre par-dessus le panoramique. Réglez sa position, sa largeur, la couleur du fond et son opacité.
- **Sur téléphone et tablette**, il s'ouvre dans un nouvel onglet. Il en va de même sur un ordinateur dont le navigateur n'affiche pas les PDF.

Le document est copié dans la visite, dans le dossier `pdf`. Si le fichier a été déplacé ou supprimé, PanoVisu vous prévient à la génération et laisse ce hotspot de côté.

Dans la rubrique *Hotspots*, le bouton **Modifier...** rouvre cette boîte.

#### Personnaliser un hotspot

![Personnalisation d'un hotspot : icône, animation et couleur](images/hotspotPersonnalisation.jpg)

Ouvrez **Personnalisation** pour donner à un hotspot sa propre icône, son animation, son agrandissement au survol et sa couleur. Sans cela, il suit les réglages de l'onglet *Modèle d'Interface*.

---

## L'éditeur d'interface

![Éditeur d'interface avec la barre de navigation, la boussole, les partages et les vignettes](images/editeurInterface.jpg)

L'onglet *Modèle d'Interface* (Ctrl+2) règle l'apparence de la visite. L'aperçu, à gauche, suit vos réglages en direct.

La couleur des rubriques indique leur état :

- **bleu** : réglages toujours présents ;
- **vert** : élément affiché dans la visite ;
- **gris** : élément désactivé.

Sous l'aperçu, choisissez l'image de fond : une image claire, une image sombre ou l'un de vos panoramiques. Vous vérifiez ainsi que les textes et les boutons restent lisibles dans tous les cas.

![Le même modèle d'interface sur l'image sombre](images/editeurInterfaceSombre.jpg)

La plupart des éléments partagent les mêmes réglages :

- une **case** qui les affiche ou les retire ;
- un **calque**, qui permet de les regrouper. Le volet *Calques*, à gauche, affiche ou masque un calque dans l'aperçu ;
- une **position**, à choisir parmi les emplacements proposés, puis un décalage **dX** et **dY** ;
- une **taille** et une **opacité**.

Deux éléments placés au même endroit se recouvrent : changez leur position ou leur décalage.

### Propriétés Générales

![Propriétés Générales : couleurs, opacité, police, boutons suivant et précédent](images/couleurTheme.jpg)

La couleur de fond, la couleur du texte, l'opacité et la police choisies ici s'appliquent à l'ensemble de l'interface. La case **Boutons Suivant/Précédent** ajoute deux boutons pour parcourir les panoramiques dans l'ordre.

### Style des infoBulles

![Style des infobulles : police, couleurs, bordure et arrondis](images/infoBulles.jpg)

L'infobulle est le texte qui apparaît au survol d'un hotspot. Réglez sa police, ses couleurs, son ombre et son opacité, puis l'épaisseur de chaque bordure et l'arrondi de chaque coin. Un exemple, en haut de la rubrique, montre le résultat.

### Hotspots Panoramique, Photo, HTML et PDF

Quatre rubriques séparées donnent à chaque type de hotspot sa propre apparence.

![Rubrique Hotspot Panoramique](images/hotspots.jpg)

![Rubrique Hotspot Photo](images/hotspotsPhoto.jpg)

![Rubrique Hotspot HTML](images/hotspotsHtml.jpg)

![Rubrique Hotspot PDF](images/hotspotsPdf.jpg)

- Choisissez une **icône** dans la liste, puis sa **couleur** et sa **taille**.
- **Importer...** ajoute votre propre icône, au format PNG ou GIF. Elle reste disponible dans tous vos projets. À l'enregistrement, une copie est placée dans le dossier `icones`, à côté du fichier du projet : gardez les deux ensemble si vous déplacez le projet.
- **Type d'animation** : aucune (*none*), pulsation, rotation, rebond, balancement, lueur, etc. L'aperçu de l'icône montre l'effet.
- **Agrandissement au survol** : l'icône grossit sous le pointeur.
- **Appliquer à tous** : applique ces réglages aux hotspots déjà créés. Sans ce bouton, l'animation et l'agrandissement ne concernent que les hotspots créés ensuite.

Gardez une icône par type de contenu : le visiteur saura à quoi s'attendre avant de cliquer.

### Titre

![Rubrique Titre](images/titre.jpg)

Affichez le titre de la visite, celui du panoramique ou les deux. Réglez la position, la police, sa taille, les couleurs, l'opacité et la largeur de la barre. **Taille adaptée au contenu** réduit la barre à la longueur du texte.

### Description

![Rubrique Description](images/description.jpg)

Cochez la case pour afficher la description du panoramique à son chargement.

### En-tête et Pied de page

![Rubrique En-tête](images/entetePied.jpg)

Ces deux rubriques ajoutent une bande au-dessus et au-dessous du panorama : logo, menu, coordonnées, mentions légales. Cochez **Afficher**, réglez la hauteur, puis choisissez le contenu :

- **Code HTML** : saisissez votre code. Les images ne sont pas copiées dans la visite, indiquez leur adresse complète (`https://...`). Les liens s'ouvrent dans un nouvel onglet.
- **Page web** : indiquez l'adresse d'une page. Si votre visite est publiée en `https://`, cette page doit l'être aussi. Certains sites refusent d'être affichés dans une autre page : leur bande reste vide.

**Tester** ouvre la bande dans votre navigateur, dans les mêmes conditions que la visite. L'aperçu de l'éditeur ne montre pas les bandes.

En plein écran, les bandes disparaissent. Sur téléphone, elles sont masquées pour laisser la place au panorama, sauf si vous cochez **Afficher sur téléphone**. Un contenu plus haut que la bande défile à l'intérieur.

### Bouton visite automatique

Ce bouton laisse le visiteur lancer la visite automatique. La rubrique reste grisée tant que la visite automatique n'est pas activée dans l'onglet *Visite*.

### Fenêtre Info et Fenêtre Aide

![Rubrique Fenêtre Info](images/fenetres.jpg)

La visite contient une fenêtre d'information et une fenêtre d'aide. Pour remplacer l'une d'elles par la vôtre, cochez la case de personnalisation, choisissez une image, puis réglez la taille, l'opacité et le décalage. Vous pouvez y ajouter un lien, avec son texte, sa couleur et sa position. Les deux rubriques fonctionnent de la même façon.

### Barre de Navigation Classique

![Rubrique Barre de Navigation Classique](images/interfaceNavigation.jpg)

Choisissez le style, la couleur, la position et l'espacement des boutons, puis les groupes à afficher :

- la **barre de déplacement** ;
- la **barre de zoom** ;
- la **barre d'outils**, avec les boutons *Plein Ecran*, *Autorotation* et *Mode Souris*.

**Mode souris au démarrage** fixe le mode de déplacement à l'ouverture de la visite :

- **Classique** : maintenez le clic et déplacez la souris pour faire tourner la vue. Plus la souris s'éloigne du point de départ, plus la rotation est rapide ; elle continue tant que le bouton reste enfoncé.
- **StreetView** : maintenez le clic pour « attraper » l'image, qui suit exactement le geste et s'arrête avec lui, comme dans Google Street View.

Le visiteur change de mode avec le bouton *Mode Souris* ; son choix est conservé d'un panoramique à l'autre. Sans barre, il garde le mode choisi ici : le réglage reste donc modifiable même si la barre est masquée. Sur écran tactile, la visite démarre toujours en mode StreetView.

### Barre de Navigation Personnalisée

![Rubrique Barre de Navigation Personnalisée](images/barrePersonnalisee.jpg)

Elle remplace la barre classique par une barre que vous dessinez vous-même : l'activer désactive l'autre. Créez-la avec le bouton *Editer* ou avec le menu Outils (Ctrl+B), puis choisissez-la ici et réglez sa position, sa taille, celle des icônes et son opacité.

**Mode souris au démarrage** est le même réglage que dans la barre classique : le modifier dans une rubrique le modifie dans l'autre.

### Plan

![Rubrique Plan](images/plan.jpg)

Affiche le plan ajouté depuis le menu *Visite*, à gauche ou à droite de l'écran. **Replié au démarrage** ne laisse d'abord voir que son onglet.

Le **radar** indique sur le plan la direction du regard. Réglez sa taille, son opacité et ses couleurs.

### Carte

![Rubrique Carte](images/carte.jpg)

Affiche une carte géographique dans la visite. Elle demande une connexion à Internet, et des panoramiques géolocalisés dans l'onglet *Visite* pour les situer.

- **Choix centre** et **Recentre carte** : fixent le centre de la carte. Vous pouvez aussi chercher une adresse.
- **Type Carte** : choisit le fond de carte.
- **Zoom**, **Largeur** et **Hauteur** : règlent la zone visible et la taille du panneau.
- **Position**, couleurs et opacité : comme pour le plan.
- **Radar** : montre la direction du regard, avec sa taille, son opacité et ses couleurs.

### Boussole

![Rubrique Boussole](images/boussole.jpg)

Choisissez un modèle, sa position, sa taille et son opacité. Avec **Aiguille Mobile**, c'est l'aiguille qui tourne avec le regard ; sans cette option, c'est le cadran.

**Importer...** ajoute votre propre boussole, au format PNG. Utilisez une image carrée à fond transparent, avec le nord en haut.

La boussole n'est juste que si vous avez indiqué le nord de chaque panoramique, par **Shift+clic droit** dans l'onglet *Visite*.

### Bouton de masquage

![Rubrique Bouton de masquage](images/masquage.jpg)

Ce bouton laisse le visiteur cacher l'interface pour profiter de l'image. Choisissez son icône et sa couleur, puis cochez ce qu'il masque : barre de navigation, boussole, titre, plan, réseaux sociaux, vignettes, menu des panoramiques, boutons Suivant/Précédent et hotspots.

### Partage

![Rubrique Partage](images/reseauxSociaux.jpg)

Ajoute des boutons de partage : **X** (anciennement Twitter), **Meta** et **Email**. La visite doit être en ligne pour que le lien partagé fonctionne.

### Vignettes

![Rubrique Vignettes](images/vignettes.jpg)

Affiche une bande de miniatures pour aller directement à un panoramique. Elle se place à gauche, à droite ou en bas, et peut être repliée au démarrage. Réglez les couleurs, la taille des images et l'opacité. Elle est surtout utile quand la visite compte plus de quelques panoramiques.

### Menu des panoramiques de la visite

![Rubrique Menu des panoramiques de la visite](images/menuVisitePanoramiques.jpg)

Propose les panoramiques dans une liste déroulante, avec ou sans leur image. Elle prend moins de place que les vignettes.

### Menu Contextuel

![Rubrique Menu Contextuel](images/menuContextuel.jpg)

Règle le menu qui s'ouvre par un clic droit dans la visite :

- passage au panoramique suivant ou précédent ;
- passage de la vue normale à la vue petite planète ;
- deux entrées personnalisées, avec leur libellé et leur adresse, par exemple vers votre page de contact.

### Logos/Images de fond

![Rubrique Logos/Images de fond](images/imagesFond.jpg)

**Ajoute une image** place un logo ou une signature sur la visite. Chaque image a sa position, sa taille, son opacité, son infobulle et son lien. **Masquable** la fait disparaître avec le bouton de masquage. Préférez un fichier PNG à fond transparent.

---

## Les Outils

### Équirectangulaire vers faces de cube

![Fenêtre de conversion d'équirectangulaire en faces de cube](images/equiCube.jpg)

Convertit un panoramique équirectangulaire, deux fois plus large que haut, en six images carrées. C'est utile pour retoucher le sol ou le plafond sans déformation.

1. Déposez les images dans la fenêtre, ou cliquez sur **Ajouter des Fichiers**.
2. Choisissez le format de sortie : BMP, JPEG ou TIFF.
3. Réglez au besoin le **masque de netteté**.
4. Cliquez sur **Lancer le traitement**.

### Faces de cube vers équirectangulaire

![Fenêtre de conversion de faces de cube en équirectangulaire](images/cubeEqui.jpg)

Réalise l'opération inverse, avec les mêmes réglages. Les six fichiers doivent porter les suffixes `_f`, `_b`, `_u`, `_d`, `_r` et `_l`.

### Redimensionner/Compresser les images

![Fenêtre Redimensionner/Compresser les images](images/redimensionner.jpg)

Allège un lot d'images avant de les utiliser dans une visite.

1. Déposez les images, ou cliquez pour les sélectionner.
2. Indiquez la largeur. La hauteur suit si **Conserver le ratio** est coché.
3. Choisissez le format (JPEG, PNG ou WEBP) et la qualité.
4. Choisissez où enregistrer : dans le dossier d'origine, avec le suffixe `_redim`, ou dans un autre dossier.

**Attention** : *Écraser les fichiers d'origine* remplace vos images sans garder de copie.

### Convertir au ratio 2:1

![Fenêtre Convertir au ratio 2:1](images/ratio.jpg)

Un panoramique complet est deux fois plus large que haut. Si le vôtre ne couvre pas toute la hauteur, cet outil le complète pour qu'il s'affiche sans déformation. Les parties manquantes peuvent être remplies en noir, avec un flou, en miroir ou avec la couleur moyenne de l'image. **Prévisualisation** montre le résultat avant le traitement. Les fichiers reçoivent le suffixe `_2to1`.

### Créer un diaporama

L'outil (Ctrl+D) rassemble des images à ouvrir depuis un hotspot :

1. Créez un diaporama et donnez-lui un nom.
2. Ajoutez les images, avec un libellé pour chacune.
3. Réglez la couleur de fond, l'opacité et le délai entre les images.
4. Visualisez le résultat, puis validez.

Dans l'onglet *Visite*, un clic gauche sur le panoramique propose alors le type *Diaporama*.

---

## L'éditeur de plan

![Éditeur de plan](images/editeurPlan.jpg)

*Section à documenter ultérieurement*

Cette section permettra de créer et configurer les mini-cartes/plans de la visite avec positionnement des panoramiques.

⏱️ Voir documentation complète dans une prochaine mise à jour.

---

## 🆘 Besoin d'aide ?

Si vous rencontrez des difficultés ou avez des questions :

- 📖 **Documentation complète** : Menu Aide → Documentation (F1)
  - Installation d'Ollama pour l'IA
  - Guides détaillés par fonctionnalité
- 🆘 **Aide contextuelle** : Menu Aide → Aide (`Ctrl+H`)
- 📧 **Support** : contact@panovisu.com (pour utilisateurs licenciés)
- 🌐 **Site web** : https://www.panovisu.com
  - Forum utilisateurs, tutoriels vidéo, FAQ

---

**EditeurPanovisu** - Créateur de visites virtuelles 360°  
Version 2.x - © 2024 - Tous droits réservés

