# Hotspot PDF — plan d'implémentation

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** un hotspot qui ouvre un PDF (fenêtre sur PC, nouvel onglet sur mobile), avec sa rubrique dans *Modèle d'Interface*.

**Architecture:** un `HotspotHTML` avec `strFichierPDF` non vide est un hotspot PDF ; il partage la liste et les points des hotspots HTML. `FichiersPDF` (sans JavaFX) nomme et copie les PDF publiés. La rubrique est une copie de celle du HTML, avec `TypeIcone.PDF`. `DialoguePDF` crée et modifie le hotspot.

**Tech Stack:** Java 25 (`--enable-preview`), JavaFX 19, JUnit 5, jQuery (`panovisu.js`).

**Spec:** `docs/superpowers/specs/2026-12-30-hotspot-pdf-design.md`

## Global Constraints

- Défauts : `pdf1.png`, `#c62828`, 25 px ; animation `none` ; icônes de 256 px au plus, PNG ou GIF.
- `fichierPDF` est le dernier champ du bloc ; la lecture découpe en 15 morceaux au plus et le bloc en aura 14.
- `iNombreImagesBouton` désigne l'icône HTML, et `-1`, `-2` les deux autres. Ne pas le décaler : l'icône PDF occupe `+1`.
- Sources en UTF-8 et CRLF ; `PanoVisu_fr.properties` en ASCII `\uXXXX` ; `PanoVisu.properties` a un BOM et ne doit pas emporter son numéro de build.
- `mvn -B -o … -Dskip.build.increment=true`. Ne pas commiter `build.num`, `derniersprojets.cfg`, `clean_emojis.py`.
- Branche `feat/hotspot-pdf`. Numéros de ligne : commit `d970a7ba`. `EP` = `EditeurPanovisu.java`, `GI` = `GestionnaireInterfaceController.java`.

## Review Focus

- « Appliquer à tous » du HTML écraserait l'icône et la couleur des PDF (`GI:9546`).
- Mobile : le gestionnaire `touchstart click` appelle `preventDefault()` ; ouvrir un onglet depuis `touchstart` est bloqué par les navigateurs. Il faut attendre le `click`.
- L'onglet est ouvert sans `noopener` dans les options, car `window.open` renverrait toujours `null` et on ne saurait plus s'il est bloqué ; `opener` est mis à `null` ensuite.
- Le serveur d'aperçu ne connaît pas `.pdf` : il enverrait `application/octet-stream`, donc un téléchargement.
- Les tableaux d'icônes ont 25 cases : la case `+1` doit exister pour toutes les barres.
- Chemin de PDF contenant `;`, `]` ou des espaces.
- Rubrique masquée par le titre : `afficheTitre` et les écouteurs de taille retirent et replacent les aperçus un par un ; l'aperçu PDF doit suivre partout.

---

### Task 1: Enregistrement, projet déplaçable et visite générée

**Files:**
- Modify: `HotspotHTML.java`, `ReferencesProjet.java`, `util/LocalHTTPServer.java`, `panovisu/panovisu.js`
- Modify: `EP:3022-3074` (descripteur), `EP:4987-5006` (écriture), `EP:6065-6126` (lecture)
- Create: `src/editeurpanovisu/FichiersPDF.java`
- Test: `FichiersPDFTest.java`, `ReferencesProjetTest.java`, `ArchiveProjetTest.java`

**Interfaces:**
- Produces: `HotspotHTML.getStrFichierPDF()/setStrFichierPDF(String)/isPDF()` ; `FichiersPDF(Path dossier)`, `Optional<String> publie(String chemin)`, `Set<String> absents()` ; `ReferencesProjet.PDF = "pdf"`.

- [ ] **Step 1 : tests qui échouent**

```java
class FichiersPDFTest {
    @TempDir Path tmp;

    private Path pdf(String nom, String contenu) throws IOException {
        Path f = tmp.resolve(nom);
        Files.createDirectories(f.getParent());
        return Files.writeString(f, contenu);
    }

    @Test
    void nomSurPourLeServeur() throws IOException {
        var pdfs = new FichiersPDF(tmp.resolve("visite/pdf"));
        assertEquals("Depliant-d-ete-1.pdf", pdfs.publie(pdf("a/Dépliant d'été (1).PDF", "x").toString()).orElseThrow());
        assertEquals("document.pdf", pdfs.publie(pdf("a/日本.pdf", "y").toString()).orElseThrow());
    }

    @Test
    void homonymesDistinctsEtMemeFichierCopieUneFois() throws IOException {
        Path dossier = tmp.resolve("visite/pdf");
        var pdfs = new FichiersPDF(dossier);
        String a = pdf("a/Plan.pdf", "un").toString();
        String b = pdf("b/plan.pdf", "deux").toString();
        assertEquals("Plan.pdf", pdfs.publie(a).orElseThrow());
        assertEquals("plan-2.pdf", pdfs.publie(b).orElseThrow());
        assertEquals("Plan.pdf", pdfs.publie(a).orElseThrow());
        assertEquals("deux", Files.readString(dossier.resolve("plan-2.pdf")));
    }

    @Test
    void fichierAbsentSignale() throws IOException {
        var pdfs = new FichiersPDF(tmp.resolve("visite/pdf"));
        String absent = tmp.resolve("rien.pdf").toString();
        assertTrue(pdfs.publie(absent).isEmpty());
        assertEquals(Set.of(absent), pdfs.absents());
    }
}
```

Dans `ReferencesProjetTest` : un bloc `[hotspotHTML==>…;nomIconeSource:;fichierPDF:<dossier>/pdf/Mon&spplan&pv1.pdf]` devient `fichierPDF:pdf/Mon&spplan&pv1.pdf` par `ecrit`, et revient à l'identique par `lit` ; un `fichierPDF:` vide reste vide. Dans `ArchiveProjetTest` : le PDF cité se retrouve en `pdf/<nom>` dans l'archive et son contenu est identique après import.

- [ ] **Step 2 :** `mvn -B -o test -Dskip.build.increment=true -Dtest='FichiersPDFTest,ReferencesProjetTest,ArchiveProjetTest'` ; attendu : échec de compilation.

- [ ] **Step 3 : code**

`FichiersPDF` :

```java
/** Copie dans la visite les PDF des hotspots, sous des noms sûrs pour tous les serveurs. */
final class FichiersPDF {
    private final Path dossier;
    private final Map<Path, String> publies = new HashMap<>();
    private final Set<String> pris = new HashSet<>();
    private final Set<String> absents = new TreeSet<>();

    FichiersPDF(Path dossier) {
        this.dossier = dossier;
    }

    /** @return le nom du fichier dans le dossier de la visite, ou vide si le PDF est absent du disque */
    Optional<String> publie(String chemin) throws IOException {
        Path source;
        try {
            source = Path.of(chemin).toAbsolutePath().normalize();
        } catch (InvalidPathException ex) {
            absents.add(chemin);
            return Optional.empty();
        }
        if (!Files.isRegularFile(source)) {
            absents.add(chemin);
            return Optional.empty();
        }
        String nom = publies.get(source);
        if (nom == null) {
            nom = nomLibre(source.getFileName().toString());
            Files.createDirectories(dossier);
            Files.copy(source, dossier.resolve(nom), StandardCopyOption.REPLACE_EXISTING);
            publies.put(source, nom);
        }
        return Optional.of(nom);
    }

    Set<String> absents() {
        return absents;
    }

    private String nomLibre(String fichier) {
        String base = Normalizer.normalize(fichier.replaceFirst("(?i)\\.pdf$", ""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^A-Za-z0-9._-]+", "-").replaceAll("^[-.]+|[-.]+$", "");
        if (base.isEmpty()) {
            base = "document";
        }
        String nom = base + ".pdf";
        for (int i = 2; !pris.add(nom.toLowerCase(Locale.ROOT)); i++) {
            nom = base + "-" + i + ".pdf";
        }
        return nom;
    }
}
```

`ReferencesProjet` : constante `PDF = "pdf"` et motif `(\[hotspotHTML==>[^\n]*?;fichierPDF:)([^;\]\n]*)`, traité comme `PANORAMIQUE` (`encode(sure.apply(PDF, decode(chemin)))`).

`EP` écriture, après `nomIconeSource` : `+ ";fichierPDF:" + ReferencesProjet.encode(HS.getStrFichierPDF())`. Lecture : `case "fichierPDF": HS.setStrFichierPDF(ReferencesProjet.decode(strValeur[1])); break;`.

`EP` export : un `FichiersPDF(Path.of(getStrRepertTemp(), "pdf"))` par génération ; vider le dossier `pdf` de l'espace temporaire avant. Pour un hotspot PDF, `publie` donne `url="pdf/<nom>"` et `type="pdf"` ; si vide, `continue`. Après la génération, si `absents()` n'est pas vide : `affiche(AlertType.WARNING, main.pdfAbsents + listeCourte(absents))` sur le fil JavaFX. `HotspotHTML.setStrFichierPDF` met `bLienExterieur` à `true` quand le chemin n'est pas vide.

`LocalHTTPServer` : `MIME_TYPES.put("pdf", "application/pdf");`

`panovisu.js` :

```js
/** Un PDF s'affiche-t-il dans une fenêtre de la visite ? Non sur mobile ou sans lecteur PDF. */
function pdfEnFenetre() {
    if (navigator.pdfViewerEnabled === false) {
        return false;
    }
    return !window.matchMedia || window.matchMedia("(hover: hover) and (pointer: fine)").matches;
}
```

Gestionnaire des hotspots, avant `evenement.preventDefault()` :

```js
numHS = parseInt($(this).attr("id").split("-")[1]);
if (arrPointsInteret[numHS].type === "pdf" && !pdfEnFenetre()) {
    // L'onglet ne s'ouvre que depuis « click » : « touchstart » doit le laisser venir.
    if (evenement.type === "click") {
        evenement.preventDefault();
        var onglet = window.open(arrPointsInteret[numHS].contenu, "_blank");
        if (onglet) {
            onglet.opener = null;
        } else {
            window.location.href = arrPointsInteret[numHS].contenu;
        }
    }
    return;
}
```

`case "pdf":` rejoint `case "html":` au clic (`afficheHTML`) et à la lecture du descripteur (`url`).

- [ ] **Step 4 :** relancer les tests ; attendu : succès.
- [ ] **Step 5 : essai de la visite.** Ajouter à la main `fichierPDF` dans un `.pvu` d'essai, générer, ouvrir par le serveur d'aperçu. PC : fenêtre et croix. Téléphone simulé : nouvel onglet, panoramique toujours en place. `pdfViewerEnabled` forcé à `false` : nouvel onglet.
- [ ] **Step 6 : commit** `feat(visite): hotspot PDF, fenetre sur PC et onglet sur mobile (#15)`

---

### Task 2: Rubrique « Hotspot PDF »

**Files:**
- Create: `theme/pdf/pdf1.png` … `pdf12.png` (copie de `docs/superpowers/specs/2026-12-30-icones-pdf/`)
- Modify: `TypeIcone.java`, `BibliothequeIcones.java:90`, `GI` (liste ci-dessous), `EP:4741-4753` (icônes utilisées), `EP:4825` (`typeDe`), `EP:2412` (icône par défaut), `EP:3052-3063`, `EP:7611`, `EP:7707`, i18n (6 fichiers)
- Test: `IconesModeleInterfaceTest.java`, `BibliothequeIconesTest.java`

**Interfaces:**
- Consumes: `HotspotHTML.isPDF()`.
- Produces: `TypeIcone.PDF("pdf", "pdf1.png", 256, true)` ; statiques `GI.strTypeHSPDF`, `GI.strNomfichierHSPDF` ; `getStrStyleHotSpotPDF()`, `getiTailleHotspotsPDF()`, `getCouleurHotspotsPDF()`, `getStrTypeAnimationPDFDefaut()`, `isbHotspotsPDFAgrandisDefaut()` ; `static void appliqueATous(Consumer<HotspotHTML> reglage, boolean pdf)`.

- [ ] **Step 1 : tests qui échouent**
  - Un modèle sans clé PDF garde `pdf1.png`, 25 px, `#c62828`, y compris après un projet qui avait d'autres valeurs.
  - `strGetTemplate()` puis `setTemplate()` rend `styleHotspotPDF=pdf5.png`, `tailleHotspotsPDF=40`, `couleurHotspotsPDF=1565c0`.
  - `styleHotspotPDF=../x.png` retombe sur `pdf1.png`.
  - Avec un hotspot HTML et un PDF dans le même panoramique, `appliqueATous(…, true)` ne modifie que le PDF, et `false` que le HTML.
- [ ] **Step 2 :** les lancer ; attendu : échec.
- [ ] **Step 3 : code.** Reprendre chaque élément HTML de `GI`, avec `PDF` pour nom et `getiNombreImagesBouton() + 1` pour case :

| Élément HTML | Lignes |
|---|---|
| champs (style, aperçus, couleur, taille, animation, survol, grille) | 359-379, 2680-2745, 2885-3043, 3123 |
| `rafraichitIconesImportees` | 3218 |
| `choisitIconeHTML` → `choisitIconePDF` | 3319-3363 |
| `chargeBarre` : image, aperçu, vignette, couleur | 3482-3542 |
| `changeCouleurHSHTML` : corps extrait en `changeCouleurIcone(int case, …)`, appelé par les deux | 3771-3805 |
| `previsualiserAnimation`, cas `"pdf"` | 3830, 4046 |
| aperçu dans le panoramique : `layoutX` 980, `layoutY` 260 | 5982-6032, 6117, 7499, 7660-7671, 11595 |
| écriture et lecture du modèle, avec retour aux défauts avant lecture | 6253-6260, 6626-6660, 7346-7349 |
| panneau et « Appliquer à tous » | 9455-9580, 11260 |
| écouteurs couleur, taille, survol | 11332, 11415-11564 |
| accesseurs | 16312, 17024, 17126, 17174, 17226 |

  Les trois tableaux de 25 cases passent à 50, comme `imgBoutons`. « Appliquer à tous » (HTML et PDF) passe par `appliqueATous`.

  Dans `EP`, chaque choix d'icône, de couleur ou de taille d'un `HotspotHTML` teste `isPDF()`. L'icône commune est publiée sous `hotspotPDF.png`.

  Textes (fr / en / de / es / pt) :
  - `interface.HSPDF` : Hotspot PDF / PDF Hotspot / PDF-Hotspot / Hotspot PDF / Hotspot PDF
  - `interface.couleurHSPDF` : couleur des Hotspots PDF / colour of the PDF Hotspots / Farbe der PDF-Hotspots / color de los Hotspots PDF / cor dos Hotspots PDF

- [ ] **Step 4 :** suite complète ; attendu : succès.
- [ ] **Step 5 :** captures de la rubrique en thème clair et sombre ; comparer à « Hotspot HTML ». Changer l'icône, la couleur et la taille : l'aperçu suit et les trois autres ne bougent pas.
- [ ] **Step 6 : commit** `feat(interface): rubrique Hotspot PDF et douze icones (#15)`

---

### Task 3: Création dans l'onglet *Visite*, aide

**Files:**
- Create: `src/editeurpanovisu/DialoguePDF.java`
- Modify: `EP:10357` (création), `EP:10781` et `EP:10805` (menu), `EP:9572-9690` et `EP:10497-10520` (point), `EP:8693-8925` (panneau), `EP:9052` (légende), i18n, `aide/aide.md`, `CLAUDE.md`
- Test: `DialoguePDFTest.java`

**Interfaces:**
- Consumes: Tasks 1 et 2.
- Produces: `DialoguePDF.affiche(Window parent, HotspotHTML hs, File dossier) : boolean` (vrai si validé ; `hs` n'est modifié qu'à la validation) ; `static String texteParDefaut(String texte, File pdf)`.

- [ ] **Step 1 : tests qui échouent.** `texteParDefaut("", new File("Plan du site.pdf"))` vaut « Plan du site » ; un texte saisi est gardé. Avec écran : « Valider » est désactivé sans fichier et s'active ensuite ; annuler laisse le hotspot intact.
- [ ] **Step 2 :** les lancer ; attendu : échec.
- [ ] **Step 3 : code.**
  - `DialoguePDF` : `Dialog<ButtonType>` avec `GridPane` — fichier et « Parcourir... » (filtre `*.pdf`, `*.PDF`), texte, position (trois boutons, icônes de la boîte HTML), largeur (400 à 1900), couleur, opacité.
  - Menu : « PDF » après « HTML » ; `case "PDF": panoAjoutePDF(x, y)`.
  - `panoAjoutePDF` : nouveau `HotspotHTML` aux coordonnées du clic, animation et survol par défaut du PDF ; ajouté seulement si la boîte est validée. L'affichage du point réutilise `afficheHSHTML`.
  - `afficheHSHTML` et le panneau : `couleursPoint(hs)` donne `CRIMSON`/`WHITE` pour un PDF ; libellé « PDF #n », numéroté parmi les PDF seulement, et de même pour les HTML ; « Modifier » ouvre `DialoguePDF`.
  - Un double-clic ou un clic sur le point ouvre la boîte qui correspond au type.
  - Légende : `elementLegende(pointLegende(Color.CRIMSON, Color.WHITE), "main.legendeHSPDF")`.
  - Textes : `main.legendeHSPDF`, `main.editePDF`, `main.pdfAbsents`, et libellés de la boîte, dans les cinq langues.
- [ ] **Step 4 :** suite complète ; attendu : succès.
- [ ] **Step 5 : essai de bout en bout.** Créer deux PDF et un HTML, en supprimer un, déplacer un point, enregistrer, rouvrir, exporter en ZIP, importer ailleurs, générer, vérifier dans le navigateur. La légende tient toujours dans la fenêtre.
- [ ] **Step 6 : aide F1** : section « Hotspot PDF » dans les deux onglets, comportement sur mobile, captures de la rubrique, du menu et de la légende. `CLAUDE.md` : état de #15, `isPDF()`, réponses à Jorge publiées.
- [ ] **Step 7 : commit** `feat(visite): creer et modifier un hotspot PDF (#15)`

---

## Vérification finale

- [ ] Suite complète et `mvn -B -o package` ; `theme/pdf` est présent dans `target/app-input`.
- [ ] Un ancien projet s'ouvre et donne la même visite qu'avant, aux nouveautés près.
- [ ] Lancer l'application pour l'essai du mainteneur, vrai téléphone compris, avant toute fusion.
