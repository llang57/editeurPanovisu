# En-tête et pied de page — conception

Demande : [discussion #14](https://github.com/llang57/editeurPanovisu/discussions/14). Conception approuvée le 2026-12-31.

## Objectif

Afficher au-dessus et au-dessous du panorama une bande dont l'auteur choisit la hauteur et le contenu : son code HTML ou l'adresse d'une page web.

## Dans la visite

| Situation | Bandes |
|---|---|
| Ordinateur, tablette | affichées, le panorama occupe la place restante |
| Plein écran | absentes : seul le panorama passe en plein écran |
| Téléphone | masquées, sauf si « Afficher sur téléphone » est coché |

Un téléphone est reconnu à la taille de l'écran : 767 pixels de large au plus, ou 500 pixels de haut au plus avec un pointeur tactile (mode paysage). Une fenêtre d'ordinateur très étroite compte donc comme un téléphone.

Chaque bande est un cadre isolé (`iframe`), quel que soit son contenu : le code saisi ne peut pas dérégler la visite, et le clavier y fonctionne (la visite capte les touches de sa propre page). En contrepartie, un menu déroulant ne dépasse pas de la bande. Un contenu trop haut défile dans la bande. Les liens du code HTML s'ouvrent dans un nouvel onglet, sauf si l'auteur a prévu autre chose (`target` ou `<base>`).

Écarté : insérer le code directement dans la page. Son CSS s'appliquerait à la visite et ses champs de saisie ne recevraient pas les touches.

L'infobulle est placée d'après sa position dans la page ; elle serait décalée de la hauteur de l'en-tête. Le calcul est corrigé pour toutes les visites. Sans bande, l'infobulle se rapproche du pointeur de quelques pixels ; c'est le seul changement.

Quand on fait glisser le panorama, les bandes ignorent la souris jusqu'au relâchement : sinon, relâcher sur une bande laisserait tourner le panorama.

## Dans l'éditeur

Deux rubriques dans *Modèle d'Interface*, après « Description » : **En-tête** et **Pied de page**. Elles ont les mêmes réglages :

- **Afficher** : la rubrique change de couleur, comme les autres rubriques actives ;
- **Hauteur**, de 20 à 400 pixels (80 pour l'en-tête, 50 pour le pied de page par défaut) ;
- **Code HTML** ou **Page web**, avec la zone de saisie correspondante. Passer de l'un à l'autre ne perd pas la saisie ;
- **Afficher sur téléphone**, décoché par défaut ;
- **Tester** : ouvre la bande dans le navigateur, dans un cadre comme dans la visite. Un site qui refuse les cadres y apparaît vide ou en erreur.

L'aperçu de *Modèle d'Interface* ne montre pas les bandes : « Tester » joue ce rôle.

Une adresse sans `http://` ni `https://` reçoit `https://`. Une adresse d'un autre type (`javascript:`, `file:`) est refusée. Une bande active mais vide, ou dont l'adresse est refusée, n'est pas publiée.

## Projet

- Deux lignes dans le modèle d'interface : `bandeEntete` et `bandePied`. Le code et l'adresse y sont encodés en Base64 : ils peuvent contenir `=`, `[`, `]`, `;`, des retours à la ligne ou `image=`, que la lecture du projet interpréterait.
- Les réglages font partie des modèles, donc charger un modèle remplace les bandes, comme les logos.
- Ancien projet ou modèle : aucune bande. Un nouveau projet n'en a pas non plus.
- La 3.4.22 et les versions antérieures ouvrent le projet, ignorent les bandes et les perdent en l'enregistrant.

## Visite générée

- Code HTML : `bandes/entete.html` et `bandes/pied.html`. Un fragment est placé dans une page complète (UTF-8, sans marge) ; une page déjà complète est gardée telle quelle, avec `<base target="_blank">` si elle n'a pas de `<base>`.
- Page web : l'adresse est chargée directement dans le cadre.
- Les images citées dans le code ne sont pas copiées : il faut leur adresse complète.
- Sans bande, `index.html` est identique, au caractère près, à celui d'aujourd'hui.

## Vérifications

- Tests : enregistrement et relecture avec tous les caractères gênants, valeurs par défaut, adresses, page publiée, `index.html` avec et sans bande, rubriques.
- Navigateur : ordinateur, tablette, téléphone (portrait et paysage), plein écran, infobulle, redimensionnement, saisie au clavier dans une bande.
- Dans l'application : saisie, enregistrement, réouverture, modèle, nouveau projet, génération.
