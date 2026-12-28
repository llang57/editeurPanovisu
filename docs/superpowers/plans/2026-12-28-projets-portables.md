# Projets déplaçables, export et import — plan d'implémentation

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** un projet se déplace avec son dossier, et s'exporte ou s'importe en un seul ZIP.

**Architecture:** `ReferencesProjet` convertit les chemins dans le texte du `.pvu`, juste avant l'écriture et juste avant l'analyse. `ArchiveProjet` s'appuie sur elle pour écrire et extraire le ZIP. Ces deux classes n'utilisent pas JavaFX ; `EditeurPanovisu` n'ajoute que les menus, les messages et le travail en arrière-plan.

**Tech Stack:** Java 25 (`--enable-preview`), JavaFX 19, `java.util.zip`, JUnit 5. Aucune nouvelle dépendance.

**Spec:** `docs/superpowers/specs/2026-12-28-projets-portables-design.md`

## Global Constraints

- Les anciens projets doivent s'ouvrir comme avant. Aucun nouveau champ dans le `.pvu` : seules les valeurs des chemins changent.
- En mémoire, les chemins restent absolus et utilisent `File.separator` : l'éditeur y cherche le nom du fichier avec `lastIndexOf(File.separator)`.
- Un enregistrement normal ne copie aucune image. Un export ne modifie pas le projet d'origine.
- Fichiers sources en UTF-8 et CRLF ; `PanoVisu_fr.properties` en ASCII avec échappements `\uXXXX`. Écrire les nouveaux fichiers `.java` en CRLF.
- Commandes : `mvn -B -o … -Dskip.build.increment=true`. Ne pas commiter `build.num`, `src/project.properties`, `configPV/derniersprojets.cfg`, ni le numéro de build de `PanoVisu.properties`.
- Travailler sur la branche `feat/projets-portables`, créée depuis `master`. Ne pas pousser sans accord.

## Review Focus

- `strFenetreInfoImage =` s'écrit avec une espace avant le `=` : sans elle, l'image d'information resterait absolue. Test `tousLesCheminsSontVus`.
- Le chemin d'une image HTML est écrit deux fois. S'ils diffèrent, la visite publiée pointe vers le disque de l'auteur. Tests `allerRetourDansLeDossierDuProjet` et `deuxImagesDansUnePage`.
- Un cube ne cite qu'une face sur six. Test `allerRetourComplet`.
- `C:\photos` ne doit pas être pris pour un chemin relatif sous Linux. Test `projetAncienDeplaceRetrouveSesFichiers`.
- `projet-photos/` n'est pas dans `projet/`. Test `fichierHorsDuDossierResteAbsolu`.
- ZIP reçu d'un tiers avec `../` ou `/` : rien ne doit être écrit. Test `archivesRefusees`.
- `$` et `\` dans un chemin passent par `replaceAll` : `Matcher.quoteReplacement` est nécessaire partout. Test `allerRetourDansLeDossierDuProjet`.

---

### Task 1: chemins relatifs

**Files:**
- Create: `src/editeurpanovisu/ReferencesProjet.java`
- Create: `docs/superpowers/plans/2026-12-28-projets-portables-traductions.py`
- Modify: `src/editeurpanovisu/EditeurPanovisu.java` (`sauveFichierProjet`, `projetCharge`, `projetChargeNom`, `avertitIconesManquantes`, encodage)
- Modify: `src/editeurpanovisu/i18n/PanoVisu*.properties`, `aide/aide.md`, `CLAUDE.md`
- Test: `src/test/java/editeurpanovisu/ReferencesProjetTest.java`

**Interfaces:**
- Produces :
  - `ReferencesProjet.encode(String)`, `decode(String)`
  - `ReferencesProjet.transforme(String texte, BinaryOperator<String> conversion)` ; la conversion reçoit la catégorie (`PANOS`, `IMAGES`, `BARRE`) et le chemin
  - `ReferencesProjet.ecrit(String texte, Path dossier) : String`
  - `ReferencesProjet.lit(String texte, Path dossier) : Lecture(String texte, Set<String> introuvables)`
  - dans `EditeurPanovisu` : `contenuProjet() : String` (chemins absolus), `affiche(AlertType, String) : Optional<ButtonType>`, `listeCourte(Set<String>) : String`

- [ ] **Step 1: créer la branche**

```bash
git switch -c feat/projets-portables master
```

- [ ] **Step 2: écrire le test** `ReferencesProjetTest.java`

```java
package editeurpanovisu;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chemins du projet, discussion #19. */
class ReferencesProjetTest {

    @TempDir
    Path racine;

    private Path cree(String chemin) throws IOException {
        Path fichier = racine.resolve(chemin);
        Files.createDirectories(fichier.getParent());
        return Files.writeString(fichier, chemin);
    }

    /** Un projet qui cite un fichier à chaque endroit possible, écrit comme le fait l'éditeur. */
    static String projet(Object pano, Object photo, Object diapo, Object plan, Object fond, Object info,
            Object aide, Object barre, Object html) {
        return "[titreVisite=>Ma visite]\n"
                + "[Panoramique=>fichier:" + ReferencesProjet.encode(pano.toString()) + ";nb:0;titre:Salon]\n"
                + "   [hotspotImage==>longitude:1.0;latitude:2.0;image:HS.png;img:p.jpg;urlImg:" + photo
                + ";couleur:#fff;info:a&dp b]\n"
                + "[Diaporama=>nom:D;fichier:null;nbImages:1]\n"
                + "   [imageDiapo==>fichierImage:" + diapo + ";fichiers:d.jpg;libelles:]\n"
                + "[Interface=>\nstrLienImageBarrePersonnalisee=" + barre + "\n"
                + "strFenetreInfoImage =" + info + "\nstrFenetreAideImage=" + aide + "\n"
                + "nombreImagesFond=1\n<image=" + fond + "#posX=left#url=#>\n]\n"
                + "[Plan=>lienImage:" + plan + ";image:plan.png;nb:0]\n"
                + "[pageHTML=>numPano:0\nnumHSHTML:0\ntexteHTML:<img src='file&dp////"
                + html.toString().replace(":", "&dp").replace(";", "&pv") + "'/>&nl<p>x</p>\nnumImages:1\n"
                + "imagePath:" + html + "\n]\n";
    }

    private static String partout(Object chemin) {
        return projet(chemin, chemin, chemin, chemin, chemin, chemin, chemin, chemin, chemin);
    }

    @Test
    void tousLesCheminsSontVus() {
        List<String> vus = new ArrayList<>();
        ReferencesProjet.transforme(projet("1", "2", "3", "4", "5", "6", "7", "8", "9"), (categorie, chemin) -> {
            vus.add(categorie + chemin);
            return chemin;
        });
        assertEquals(Set.of("panos1", "images2", "images3", "images4", "images5", "images6", "images7", "barre8",
                "images9"), Set.copyOf(vus));
        assertEquals(9, vus.size());
    }

    @Test
    void allerRetourDansLeDossierDuProjet() throws IOException {
        Path image = cree("projet/médias/a b $1.jpg");
        String absolu = partout(image);
        String ecrit = ReferencesProjet.ecrit(absolu, racine.resolve("projet"));
        assertEquals(partout("médias/a b $1.jpg"), ecrit);
        ReferencesProjet.Lecture lecture = ReferencesProjet.lit(ecrit, racine.resolve("projet"));
        assertEquals(absolu, lecture.texte());
        assertTrue(lecture.introuvables().isEmpty());
    }

    @Test
    void fichierHorsDuDossierResteAbsolu() throws IOException {
        String absolu = partout(cree("projet-photos/a.jpg"));
        assertEquals(absolu, ReferencesProjet.ecrit(absolu, racine.resolve("projet")));
        assertEquals(absolu, ReferencesProjet.lit(absolu, racine.resolve("projet")).texte());
    }

    @Test
    void crochetsConserves() throws IOException {
        Path image = cree("projet/a[1].jpg");
        assertEquals(partout("a[1].jpg"), ReferencesProjet.ecrit(partout(image), racine.resolve("projet")));
    }

    @Test
    void projetAncienDeplaceRetrouveSesFichiers() throws IOException {
        Path image = cree("nouveau/panos/salon.jpg");
        cree("nouveau/salon.jpg");
        for (String ancien : List.of("C:\\visites\\ancien\\panos\\salon.jpg", "/home/moi/ancien/panos/salon.jpg")) {
            ReferencesProjet.Lecture lecture = ReferencesProjet.lit(partout(ancien), racine.resolve("nouveau"));
            assertEquals(partout(image), lecture.texte());
            assertTrue(lecture.introuvables().isEmpty());
        }
    }

    @Test
    void introuvablesSignalesUneFois() {
        ReferencesProjet.Lecture lecture = ReferencesProjet.lit(partout("panos/absent.jpg"), racine);
        String attendu = racine.toAbsolutePath().resolve("panos" + File.separator + "absent.jpg").toString();
        assertEquals(Set.of(attendu), lecture.introuvables());
        assertEquals(partout("panos/absent.jpg"), ReferencesProjet.ecrit(lecture.texte(), racine));
    }

    @Test
    void valeursVidesIgnorees() {
        for (String vide : List.of("", "null")) {
            String texte = partout(vide).replace("imagePath:" + vide + "\n", "");
            ReferencesProjet.Lecture lecture = ReferencesProjet.lit(texte, racine);
            assertEquals(texte, lecture.texte());
            assertTrue(lecture.introuvables().isEmpty());
        }
    }

    @Test
    void deuxImagesDansUnePage() {
        String page = "[pageHTML=>numPano:0\nnumHSHTML:0\ntexteHTML:<img src='file&dp////a.jpg'/>"
                + "<img src='file&dp////b.jpg'/>\nnumImages:2\nimagePath:a.jpg\nimagePath:b.jpg\n]\n";
        String echange = ReferencesProjet.transforme(page, (c, chemin) -> chemin.equals("a.jpg") ? "b.jpg" : "a.jpg");
        assertTrue(echange.contains("file&dp////b.jpg'/><img src='file&dp////a.jpg'"));
        assertTrue(echange.contains("imagePath:b.jpg\nimagePath:a.jpg"));
        assertFalse(echange.contains("a.jpg'/><img src='file&dp////a.jpg"));
    }
}
```

- [ ] **Step 3: vérifier qu'il échoue**

Run: `mvn -B -o test -Dtest=ReferencesProjetTest -Dskip.build.increment=true`
Expected: échec de compilation, `cannot find symbol: variable ReferencesProjet`

- [ ] **Step 4: écrire** `ReferencesProjet.java`

```java
package editeurpanovisu;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Chemins des fichiers cités dans le texte d'un projet .pvu : relatifs dans le fichier, absolus en
 * mémoire. Sans dépendance à JavaFX.
 *
 * @see <a href="https://github.com/llang57/editeurPanovisu/discussions/19">discussion #19</a>
 */
final class ReferencesProjet {

    static final String PANOS = "panos";
    static final String IMAGES = "images";
    static final String BARRE = "barre";

    private static final String[] CODES = {"&lbrack", "&rbrack", "&pv", "&sp"};
    private static final String[] CARACTERES = {"[", "]", ";", " "};

    private static final Pattern PANORAMIQUE = Pattern.compile("(\\[Panoramique=>fichier:)([^;\\]\\n]*)");
    /** Champs « clé:valeur; ». Un « ] » dans le nom du fichier n'est pas pris pour la fin du bloc. */
    private static final Pattern CHAMP = Pattern.compile(
            "(\\[hotspotImage==>[^\\n]*?;urlImg:|\\[imageDiapo==>fichierImage:|\\[Plan=>lienImage:)"
            + "([^;\\n]*?)(?=;|\\]?$)", Pattern.MULTILINE);
    /** Modèle d'interface ; « strFenetreInfoImage » y est écrit avec une espace avant le « = ». */
    private static final Pattern INTERFACE = Pattern.compile(
            "^(<image=|strFenetreInfoImage ?=|strFenetreAideImage ?=)([^#\\n]*)", Pattern.MULTILINE);
    private static final Pattern BARRE_PERSO = Pattern.compile(
            "^(strLienImageBarrePersonnalisee=)([^\\n]*)", Pattern.MULTILINE);
    private static final Pattern PAGE_HTML = Pattern.compile("(?s)\\[pageHTML=>.*?\\n\\](?=\\n|$)");
    private static final Pattern IMAGE_HTML = Pattern.compile("^(imagePath:)([^\\n]+)", Pattern.MULTILINE);
    private static final Pattern ABSOLU = Pattern.compile("^(?:[A-Za-z]:)?[\\\\/].*", Pattern.DOTALL);

    /** Texte aux chemins absolus, et chemins des fichiers qui n'ont pas été retrouvés. */
    record Lecture(String texte, Set<String> introuvables) {
    }

    private ReferencesProjet() {
    }

    static String encode(String fichier) {
        for (int i = 0; i < CODES.length; i++) {
            fichier = fichier.replace(CARACTERES[i], CODES[i]);
        }
        return fichier;
    }

    static String decode(String fichier) {
        for (int i = 0; i < CODES.length; i++) {
            fichier = fichier.replace(CODES[i], CARACTERES[i]);
        }
        return fichier;
    }

    /**
     * Remplace chaque chemin du projet.
     *
     * @param conversion reçoit la catégorie ({@link #PANOS}, {@link #IMAGES}, {@link #BARRE}) et le chemin
     */
    static String transforme(String texte, BinaryOperator<String> conversion) {
        BinaryOperator<String> sure = (categorie, chemin)
                -> chemin.isBlank() || chemin.equals("null") ? chemin : conversion.apply(categorie, chemin);
        texte = remplace(PANORAMIQUE, texte, chemin -> encode(sure.apply(PANOS, decode(chemin))));
        texte = remplace(CHAMP, texte, chemin -> sure.apply(IMAGES, chemin));
        texte = remplace(INTERFACE, texte, chemin -> sure.apply(IMAGES, chemin));
        texte = remplace(BARRE_PERSO, texte, chemin -> sure.apply(BARRE, chemin));
        return PAGE_HTML.matcher(texte).replaceAll(
                page -> Matcher.quoteReplacement(transformePage(page.group(), sure)));
    }

    private static String remplace(Pattern motif, String texte, UnaryOperator<String> conversion) {
        return motif.matcher(texte).replaceAll(
                m -> Matcher.quoteReplacement(m.group(1) + conversion.apply(m.group(2))));
    }

    /** Le chemin d'une image est écrit deux fois : ligne « imagePath: » et attribut src du texte. */
    private static String transformePage(String page, BinaryOperator<String> conversion) {
        Map<String, String> sources = new LinkedHashMap<>();
        page = remplace(IMAGE_HTML, page, ancien -> {
            String nouveau = conversion.apply(IMAGES, ancien);
            sources.put(source(ancien), source(nouveau));
            return nouveau;
        });
        if (sources.isEmpty()) {
            return page;
        }
        // Une seule passe, le plus long d'abord : un remplacement n'en défait pas un autre.
        Pattern toutes = Pattern.compile(sources.keySet().stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .map(Pattern::quote).collect(Collectors.joining("|")));
        return toutes.matcher(page).replaceAll(m -> Matcher.quoteReplacement(sources.get(m.group())));
    }

    private static String source(String chemin) {
        return ("file:////" + chemin).replace(":", "&dp").replace(";", "&pv");
    }

    /** Pour l'enregistrement : les fichiers rangés sous le dossier du projet deviennent relatifs. */
    static String ecrit(String texte, Path dossier) {
        Path base = dossier.toAbsolutePath().normalize();
        return transforme(texte, (categorie, chemin) -> relatif(chemin, base));
    }

    private static String relatif(String chemin, Path base) {
        try {
            Path fichier = Path.of(chemin).normalize();
            if (fichier.startsWith(base) && !fichier.equals(base)) {
                return base.relativize(fichier).toString().replace(File.separatorChar, '/');
            }
        } catch (InvalidPathException ex) {
            // Chemin d'un autre système : il est gardé tel quel.
        }
        return chemin;
    }

    /** Pour l'ouverture : tous les chemins redeviennent absolus, avec le séparateur du système. */
    static Lecture lit(String texte, Path dossier) {
        Path base = dossier.toAbsolutePath().normalize();
        Set<String> introuvables = new TreeSet<>();
        String resultat = transforme(texte, (categorie, chemin) -> {
            String trouve = absolu(chemin, base);
            if (!existe(trouve)) {
                introuvables.add(trouve);
            }
            return trouve;
        });
        return new Lecture(resultat, introuvables);
    }

    private static String absolu(String chemin, Path base) {
        if (existe(chemin) && ABSOLU.matcher(chemin).matches()) {
            return chemin;
        }
        String[] segments = chemin.split("[\\\\/]+");
        try {
            if (!ABSOLU.matcher(chemin).matches()) {
                Path fichier = base.resolve(String.join(File.separator, segments)).normalize();
                return !Files.isRegularFile(fichier) && existe(chemin) ? chemin : fichier.toString();
            }
            // Projet déplacé : la fin du chemin est cherchée dans son dossier, la plus longue d'abord.
            for (int i = 1; i < segments.length; i++) {
                Path fichier = base;
                for (int j = i; j < segments.length; j++) {
                    fichier = fichier.resolve(segments[j]);
                }
                if (fichier.normalize().startsWith(base) && Files.isRegularFile(fichier)) {
                    return fichier.normalize().toString();
                }
            }
        } catch (InvalidPathException ex) {
            // Chemin impossible sur ce système : il sera signalé comme introuvable.
        }
        return chemin;
    }

    private static boolean existe(String chemin) {
        try {
            return Files.isRegularFile(Path.of(chemin));
        } catch (InvalidPathException ex) {
            return false;
        }
    }
}
```

- [ ] **Step 5: vérifier que le test passe**

Run: `mvn -B -o test -Dtest=ReferencesProjetTest -Dskip.build.increment=true`
Expected: `Tests run: 8, Failures: 0`

- [ ] **Step 6: brancher l'enregistrement et l'ouverture** dans `src/editeurpanovisu/EditeurPanovisu.java`

**Supprimer l'encodage, désormais dans `ReferencesProjet`**

Remplacer :

```java
    static String[] strEncode = { "&lbrack", "&rbrack", "&pv", "&sp" };
    static String[] strDecode = { "[", "]", ";", " " };

    private static String strEncodeFichier(String strFichier) {
        for (int i = 0; i < strEncode.length; i++) {
            strFichier = strFichier.replace(strDecode[i], strEncode[i]);
        }
        return strFichier;
    }

    private static String strDecodeFichier(String strFichier) {
        for (int i = 0; i < strEncode.length; i++) {
            strFichier = strFichier.replace(strEncode[i], strDecode[i]);
        }
        return strFichier;
    }
```

par rien (supprimer).

**Écriture du panoramique**

Remplacer :

```java
strEncodeFichier(getPanoramiquesProjet()[i].getStrNomFichier())
```

par :

```java
ReferencesProjet.encode(getPanoramiquesProjet()[i].getStrNomFichier())
```

**Lecture du panoramique**

Remplacer :

```java
strDecodeFichier(strValeur[1])
```

par :

```java
ReferencesProjet.decode(strValeur[1])
```

**`sauveFichierProjet()` : le contenu passe dans une méthode à part**

Remplacer :

```java
        getStPrincipal().setTitle("Panovisu v" + strNumVersion.split("-")[0] + " : " + fileProjet.getAbsolutePath());

        String strContenuFichier = "";
        TextField tfVisite
```

par :

```java
        getStPrincipal().setTitle("Panovisu v" + strNumVersion.split("-")[0] + " : " + fileProjet.getAbsolutePath());

        String strContenuFichier = ReferencesProjet.ecrit(contenuProjet(),
                fileProjet.getAbsoluteFile().getParentFile().toPath());
        fileProjet.setWritable(true);
        OutputStreamWriter oswFichierPVU = new OutputStreamWriter(new FileOutputStream(fileProjet), "UTF-8");
        try (BufferedWriter bwFichierPVU = new BufferedWriter(oswFichierPVU)) {
            bwFichierPVU.write(strContenuFichier);
        }
        try {
            GestionnaireInterfaceController.getBibliothequeIcones()
                    .copieVersProjet(fileProjet.getAbsoluteFile().getParentFile().toPath(), iconesUtilisees());
        } catch (IOException ex) {
            Logger.getLogger(EditeurPanovisu.class.getName()).log(Level.WARNING, null, ex);
            Alert alerteIcones = new Alert(AlertType.WARNING);
            alerteIcones.setHeaderText(null);
            alerteIcones.setContentText(rbLocalisation.getString("main.iconesNonCopiees"));
            alerteIcones.showAndWait();
        }
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(rbLocalisation.getString("main.dialog.sauveProjet"));
        alert.setHeaderText(null);
        alert.setContentText(rbLocalisation.getString("main.dialog.sauveProjetMessage"));
        alert.showAndWait();
    }

    /** Texte du projet ouvert, avec des chemins absolus. */
    private static String contenuProjet() {
        String strContenuFichier = "";
        TextField tfVisite
```

**Un projet sans panoramique ne doit pas faire échouer l'écriture**

Remplacer :

```java
        strOrdrePanos = strOrdrePanos.substring(0, strOrdrePanos.length() - 1);
        strContenuFichier += "[OrdrePanos
```

par :

```java
        if (!strOrdrePanos.isEmpty()) {
            strOrdrePanos = strOrdrePanos.substring(0, strOrdrePanos.length() - 1);
        }
        strContenuFichier += "[OrdrePanos
```

**Fin de `contenuProjet()` : l'ancienne fin de `sauveFichierProjet()` disparaît**

Remplacer :

```java
                    strContenuFichier += "]\n";
                }
            }
        }
        fileProjet.setWritable(true);
        OutputStreamWriter oswFichierPVU = new OutputStreamWriter(new FileOutputStream(fileProjet), "UTF-8");
        try (BufferedWriter bwFichierPVU = new BufferedWriter(oswFichierPVU)) {
            bwFichierPVU.write(strContenuFichier);
        }
        try {
            GestionnaireInterfaceController.getBibliothequeIcones()
                    .copieVersProjet(fileProjet.getAbsoluteFile().getParentFile().toPath(), iconesUtilisees());
        } catch (IOException ex) {
            Logger.getLogger(EditeurPanovisu.class.getName()).log(Level.WARNING, null, ex);
            Alert alerteIcones = new Alert(AlertType.WARNING);
            alerteIcones.setHeaderText(null);
            alerteIcones.setContentText(rbLocalisation.getString("main.iconesNonCopiees"));
            alerteIcones.showAndWait();
        }
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(rbLocalisation.getString("main.dialog.sauveProjet"));
        alert.setHeaderText(null);
        alert.setContentText(rbLocalisation.getString("main.dialog.sauveProjetMessage"));
        alert.showAndWait();
    }
```

par :

```java
                    strContenuFichier += "]\n";
                }
            }
        }
        return strContenuFichier;
    }
```

**Les deux ouvertures (`projetCharge` et `projetChargeNom`)** (2 occurrences, toutes à remplacer)

Remplacer :

```java
                    recupereIconesProjet();
                    taskAnalysePVU = tskAnalyseFichierPVU(strTexte);
```

par :

```java
                    recupereIconesProjet();
                    taskAnalysePVU = tskAnalyseFichierPVU(rendCheminsAbsolus(strTexte));
```

**Un seul message pour les fichiers et les icônes manquants**

Remplacer :

```java
    private static void avertitIconesManquantes() {
        Set<String> noms = GestionnaireInterfaceController.videIconesManquantes();
        if (!noms.isEmpty()) {
            Alert alerte = new Alert(AlertType.WARNING);
            alerte.initOwner(getStPrincipal());
            alerte.setHeaderText(null);
            alerte.setContentText(rbLocalisation.getString("main.iconesManquantes") + "\n\n"
                    + String.join("\n", new TreeSet<>(noms)));
            alerte.showAndWait();
        }
    }
```

par :

```java
    /** Fichiers du projet ouvert qui n'ont pas été retrouvés ; vidé une fois signalés. */
    private static Set<String> fichiersIntrouvables = Set.of();

    private static String rendCheminsAbsolus(String texte) {
        ReferencesProjet.Lecture lecture = ReferencesProjet.lit(texte,
                fileProjet.getAbsoluteFile().getParentFile().toPath());
        fichiersIntrouvables = lecture.introuvables();
        return lecture.texte();
    }

    private static void avertitElementsManquants() {
        List<String> messages = new ArrayList<>();
        if (!fichiersIntrouvables.isEmpty()) {
            messages.add(rbLocalisation.getString("main.fichiersIntrouvables") + "\n\n"
                    + listeCourte(fichiersIntrouvables));
            fichiersIntrouvables = Set.of();
        }
        Set<String> icones = GestionnaireInterfaceController.videIconesManquantes();
        if (!icones.isEmpty()) {
            messages.add(rbLocalisation.getString("main.iconesManquantes") + "\n\n" + listeCourte(icones));
        }
        if (!messages.isEmpty()) {
            affiche(AlertType.WARNING, String.join("\n\n", messages));
        }
    }

    /** Une liste trop longue ferait sortir les boutons de l'écran. */
    private static String listeCourte(Set<String> noms) {
        String liste = new TreeSet<>(noms).stream().limit(15).collect(Collectors.joining("\n"));
        return noms.size() > 15 ? liste + "\n… (+" + (noms.size() - 15) + ")" : liste;
    }

    private static Optional<ButtonType> affiche(AlertType type, String message) {
        Alert alerte = new Alert(type);
        alerte.initOwner(getStPrincipal());
        alerte.setHeaderText(null);
        alerte.setContentText(message);
        alerte.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alerte.showAndWait();
    }
```

**Appel après l'ouverture d'un projet**

Remplacer :

```java
Platform.runLater(EditeurPanovisu::avertitIconesManquantes);
```

par :

```java
Platform.runLater(EditeurPanovisu::avertitElementsManquants);
```

**Appel après l'ouverture d'un modèle**

Remplacer :

```java
                avertitIconesManquantes();
```

par :

```java
                avertitElementsManquants();
```

**Import**

Remplacer :

```java
import java.util.logging.Logger;
```

par :

```java
import java.util.logging.Logger;
import java.util.stream.Collectors;
```

**Import (`Region`)**

Remplacer :

```java
import javafx.scene.layout.Pane;
```

par :

```java
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
```

- [ ] **Step 7: ajouter les textes**

Créer `docs/superpowers/plans/2026-12-28-projets-portables-traductions.py` :

```python
"""Ajoute les textes d'une étape après « sauverProjetSous ». Usage : python -X utf8 traductions.py <étape>
Lancer depuis la racine du dépôt. Prépare aussi le commit (git add) sans le numéro de build local."""
import subprocess, sys

DOSSIER = "src/editeurpanovisu/i18n/PanoVisu"
LANGUES = ["", "_en", "_fr", "_de", "_es_ES", "_pt"]
TEXTES = {  # clé : anglais, français, allemand, espagnol, portugais
    1: {"main.fichiersIntrouvables": (
        "These project files were not found:", "Ces fichiers du projet sont introuvables :",
        "Diese Projektdateien wurden nicht gefunden:", "No se encontraron estos archivos del proyecto:",
        "Estes ficheiros do projeto não foram encontrados:")},
    2: {"exporterProjet": (
            "Export project (ZIP)...", "Exporter le projet (ZIP)...", "Projekt exportieren (ZIP)...",
            "Exportar proyecto (ZIP)...", "Exportar projeto (ZIP)..."),
        "main.exportFichiersAbsents": (
            "These files were not found and will be missing from the ZIP. Export anyway?",
            "Ces fichiers sont introuvables et manqueront dans le ZIP. Exporter quand même ?",
            "Diese Dateien wurden nicht gefunden und fehlen in der ZIP-Datei. Trotzdem exportieren?",
            "No se encontraron estos archivos y faltarán en el ZIP. ¿Exportar de todos modos?",
            "Estes ficheiros não foram encontrados e faltarão no ZIP. Exportar mesmo assim?"),
        "main.exportReussi": (
            "Project exported:", "Projet exporté :", "Projekt exportiert:", "Proyecto exportado:",
            "Projeto exportado:"),
        "main.exportErreur": (
            "The project could not be exported.", "Le projet n'a pas pu être exporté.",
            "Das Projekt konnte nicht exportiert werden.", "No se pudo exportar el proyecto.",
            "Não foi possível exportar o projeto.")},
    3: {"importerProjet": (
            "Import project (ZIP)...", "Importer un projet (ZIP)...", "Projekt importieren (ZIP)...",
            "Importar proyecto (ZIP)...", "Importar projeto (ZIP)..."),
        "main.importChoixDossier": (
            "Folder in which to create the project", "Dossier où créer le projet",
            "Ordner, in dem das Projekt angelegt wird", "Carpeta donde crear el proyecto",
            "Pasta onde criar o projeto"),
        "main.importDossierRefuse": (
            "Choose a folder whose path contains none of these characters: [ ] ; # = | < >",
            "Choisissez un dossier dont le chemin ne contient aucun de ces caractères : [ ] ; # = | < >",
            "Wählen Sie einen Ordner, dessen Pfad keines dieser Zeichen enthält: [ ] ; # = | < >",
            "Elija una carpeta cuya ruta no contenga ninguno de estos caracteres: [ ] ; # = | < >",
            "Escolha uma pasta cujo caminho não contenha nenhum destes caracteres: [ ] ; # = | < >"),
        "main.importErreur": (
            "This ZIP could not be imported. It must contain exactly one project (.pvu).",
            "Ce ZIP n'a pas pu être importé. Il doit contenir un seul projet (.pvu).",
            "Diese ZIP-Datei konnte nicht importiert werden. Sie muss genau ein Projekt (.pvu) enthalten.",
            "No se pudo importar este ZIP. Debe contener un solo proyecto (.pvu).",
            "Não foi possível importar este ZIP. Deve conter um único projeto (.pvu).")},
}
COLONNE = {"": 0, "_en": 0, "_fr": 1, "_de": 2, "_es_ES": 3, "_pt": 4}


def ajoute(contenu, langue, etape):
    lignes = []
    for cle, textes in TEXTES[etape].items():
        assert ("\n" + cle + "=").encode() not in contenu, cle
        texte = textes[COLONNE[langue]]
        if langue == "_fr":
            texte = "".join(c if ord(c) < 128 else "\\u%04x" % ord(c) for c in texte)
        lignes.append(f"{cle}={texte}\r\n".encode())
    debut = contenu.index(b"\nsauverProjetSous=") + 1
    fin = contenu.index(b"\n", debut) + 1
    return contenu[:fin] + b"".join(lignes) + contenu[fin:]


if __name__ == "__main__":
    etape = int(sys.argv[1])
    for langue in LANGUES:
        chemin = f"{DOSSIER}{langue}.properties"
        with open(chemin, "rb") as f:
            nouveau = ajoute(f.read(), langue, etape)
        with open(chemin, "wb") as f:
            f.write(nouveau)
        if langue:
            subprocess.run(["git", "add", chemin], check=True)
        else:  # le numéro de build modifié localement reste hors du commit
            valide = ajoute(subprocess.run(["git", "show", f":{chemin}"], check=True, capture_output=True).stdout,
                            langue, etape)
            objet = subprocess.run(["git", "hash-object", "-w", "--no-filters", "--stdin"], input=valide,
                                   check=True, capture_output=True).stdout.decode().strip()
            subprocess.run(["git", "update-index", "--cacheinfo", f"100644,{objet},{chemin}"], check=True)
```

Run: `python -X utf8 docs/superpowers/plans/2026-12-28-projets-portables-traductions.py 1`
Expected: aucune sortie ; `git diff --cached --stat` montre 1 ligne ajoutée dans chacun des 6 fichiers.

- [ ] **Step 8: documentation**

Dans `aide/aide.md`, ajouter ce paragraphe après « Quitter l'application », séparé de la liste par une ligne vide :

```markdown
**Déplacer un projet.** Rangez vos images dans le dossier du projet, ou dans ses sous-dossiers : vous pourrez déplacer le dossier entier sans rien corriger. Les images rangées ailleurs restent à leur place et sont retrouvées par leur chemin complet. Si des fichiers manquent à l'ouverture, PanoVisu en affiche la liste. Un projet enregistré ainsi ne retrouve pas ses images dans la version 3.4.20 ou une version antérieure.
```

Dans `CLAUDE.md`, à la fin de la section « `.pvu` project format » :

```markdown
**File paths are relative on disk, absolute in memory.** `ReferencesProjet` rewrites them in the project text:
`ecrit()` just before saving, `lit()` just before parsing. Files outside the project folder stay absolute. Any new
field that holds a user file path must be added to its patterns, otherwise it breaks when the project is moved.
```

- [ ] **Step 9: tous les tests**

Run: `mvn -B -o test -Dskip.build.increment=true`
Expected: `BUILD SUCCESS`, 70 tests (62 + 8)

- [ ] **Step 10: vérification manuelle** avec une copie de projet, jamais l'original

1. Ouvrir un projet d'avant la modification : il s'affiche comme avant.
2. L'enregistrer sous un nouveau nom dans un dossier contenant ses panoramiques : le `.pvu` contient `fichier:` suivi d'un chemin relatif.
3. Fermer, déplacer le dossier, rouvrir : tout s'affiche, sans message.
4. Renommer un panoramique et une photo, rouvrir : un seul message liste les deux.
5. Générer la visite et l'ouvrir dans un navigateur, avec une page HTML illustrée.

- [ ] **Step 11: commit**

```bash
git add src/editeurpanovisu/ReferencesProjet.java src/test/java/editeurpanovisu/ReferencesProjetTest.java src/editeurpanovisu/EditeurPanovisu.java docs/superpowers/plans/2026-12-28-projets-portables-traductions.py aide/aide.md CLAUDE.md
git diff --cached --stat   # ni build.num, ni project.properties, ni derniersprojets.cfg
git commit -m "feat(projet): chemins relatifs dans le .pvu (#19)" -m "Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"
```

---

### Task 2: export ZIP

**Files:**
- Create: `src/editeurpanovisu/ArchiveProjet.java`
- Modify: `src/editeurpanovisu/EditeurPanovisu.java` (menu Projets, `exporterProjet`)
- Modify: `src/editeurpanovisu/i18n/PanoVisu*.properties`, `aide/aide.md`
- Test: `src/test/java/editeurpanovisu/ArchiveProjetTest.java`

La classe est écrite en entier ici, import compris : le test principal est un aller-retour. Le menu d'import vient à la tâche 3.

**Interfaces:**
- Consumes: `ReferencesProjet.transforme`, `contenuProjet()`, `affiche(...)`, `listeCourte(...)`, `iconesUtilisees()`, `BibliothequeIcones.copieVersProjet(Path, Map)`
- Produces :
  - `ArchiveProjet.prepare(String texte) : Contenu(String texte, Map<String, Path> fichiers, Set<String> introuvables)`
  - `ArchiveProjet.exporte(Contenu, String nomPvu, Path dossierIcones, Path zip) throws IOException`
  - `ArchiveProjet.importe(Path zip, Path parent) : Path` (le `.pvu` extrait) `throws IOException`
  - `ArchiveProjet.cheminUtilisable(Path) : boolean`, `supprime(Path) throws IOException`
  - dans `EditeurPanovisu` : `lanceTache(String nom, Callable<T>, Consumer<T>, String cleErreur)`, `dossierDeDepart() : File`, `mniExporteProjet`

- [ ] **Step 1: écrire le test** `ArchiveProjetTest.java`

```java
package editeurpanovisu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Export et import d'un projet complet, discussion #19. */
class ArchiveProjetTest {

    @TempDir
    Path racine;

    private Path cree(String chemin) throws IOException {
        Path fichier = racine.resolve(chemin);
        Files.createDirectories(fichier.getParent());
        return Files.writeString(fichier, chemin);
    }

    private Path zip(String nom, String... entrees) throws IOException {
        Path zip = racine.resolve(nom);
        try (ZipOutputStream sortie = new ZipOutputStream(Files.newOutputStream(zip))) {
            for (String entree : entrees) {
                sortie.putNextEntry(new ZipEntry(entree));
                sortie.write(entree.getBytes());
                sortie.closeEntry();
            }
        }
        return zip;
    }

    private List<String> contenu(Path dossier) throws IOException {
        try (Stream<Path> chemins = Files.list(dossier)) {
            return chemins.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void allerRetourComplet() throws IOException {
        Path cube = cree("a/cube_f.jpg");
        for (String face : List.of("b", "u", "d", "r", "l")) {
            cree("a/cube_" + face + ".jpg");
        }
        cree("a/cube_fVignette.jpg");
        Path photo = cree("b/salon.jpg");
        Path homonyme = cree("c/Salon.jpg");
        Path barre = cree("d/barre.png");
        cree("d/barre.shp");
        cree("ic/icones/hotspots/etoile-1a2b3c4d.png");
        String projet = ReferencesProjetTest.projet(cube, photo, homonyme, photo, photo, "", "", barre, homonyme);

        ArchiveProjet.Contenu contenu = ArchiveProjet.prepare(projet);
        assertTrue(contenu.introuvables().isEmpty());
        assertEquals(Set.of("panos/cube_f.jpg", "panos/cube_b.jpg", "panos/cube_u.jpg", "panos/cube_d.jpg",
                "panos/cube_r.jpg", "panos/cube_l.jpg", "panos/cube_fVignette.jpg", "images/salon.jpg",
                "images/2/Salon.jpg", "barre/barre.png", "barre/barre.shp"), contenu.fichiers().keySet());

        Path zip = racine.resolve("Ma visite.zip");
        ArchiveProjet.exporte(contenu, "visite.pvu", racine.resolve("ic"), zip);
        Path parent = Files.createDirectory(racine.resolve("import"));
        Path pvu = ArchiveProjet.importe(zip, parent);

        Path dossier = parent.resolve("Ma visite");
        assertEquals(dossier.resolve("visite.pvu"), pvu);
        assertTrue(Files.exists(dossier.resolve("icones/hotspots/etoile-1a2b3c4d.png")));
        ReferencesProjet.Lecture lecture = ReferencesProjet.lit(Files.readString(pvu), dossier);
        assertTrue(lecture.introuvables().isEmpty());
        Path images = dossier.resolve("images");
        assertEquals(ReferencesProjetTest.projet(dossier.resolve("panos").resolve("cube_f.jpg"),
                images.resolve("salon.jpg"), images.resolve("2").resolve("Salon.jpg"), images.resolve("salon.jpg"),
                images.resolve("salon.jpg"), "", "", dossier.resolve("barre").resolve("barre.png"),
                images.resolve("2").resolve("Salon.jpg")), lecture.texte());
        assertEquals("c/Salon.jpg", Files.readString(images.resolve("2/Salon.jpg")));
    }

    @Test
    void fichierAbsentSignale() {
        String absent = racine.resolve("absent.jpg").toString();
        ArchiveProjet.Contenu contenu = ArchiveProjet.prepare(
                ReferencesProjetTest.projet(absent, "null", absent, "", "", "", "", "", absent));
        assertEquals(Set.of(absent), contenu.introuvables());
        assertTrue(contenu.fichiers().isEmpty());
    }

    @Test
    void exportRateNeRemplacePasLeZip() throws IOException {
        Path zip = cree("sortie/visite.zip");
        Path photo = cree("a.jpg");
        ArchiveProjet.Contenu contenu = ArchiveProjet.prepare(
                ReferencesProjetTest.projet(photo, "", "", "", "", "", "", "", photo));
        Files.delete(photo);
        assertThrows(IOException.class, () -> ArchiveProjet.exporte(contenu, "v.pvu", racine, zip));
        assertEquals("sortie/visite.zip", Files.readString(zip));
        assertEquals(List.of("visite.zip"), contenu(zip.getParent()));
    }

    @Test
    void importNEcraseRien() throws IOException {
        Path zip = zip("visite.zip", "v.pvu", "panos/a.jpg");
        Path parent = Files.createDirectory(racine.resolve("import"));
        cree("import/visite/v.pvu");
        assertEquals(parent.resolve("visite-2").resolve("v.pvu"), ArchiveProjet.importe(zip, parent));
        assertEquals("import/visite/v.pvu", Files.readString(parent.resolve("visite/v.pvu")));
    }

    @Test
    void archivesRefusees() throws IOException {
        Path parent = Files.createDirectory(racine.resolve("import"));
        for (Path zip : List.of(zip("sortie.zip", "v.pvu", "../pirate.txt"), zip("absolu.zip", "v.pvu", "/pirate.txt"),
                zip("vide.zip", "a.jpg"), zip("deux.zip", "a.pvu", "b.pvu"), cree("faux.zip"))) {
            assertThrows(IOException.class, () -> ArchiveProjet.importe(zip, parent), zip.toString());
        }
        assertTrue(contenu(parent).isEmpty());
        assertFalse(Files.exists(racine.resolve("pirate.txt")));
    }

    @Test
    void separateursDuFormatEvites() throws IOException {
        Path parent = Files.createDirectory(racine.resolve("import"));
        Path pvu = ArchiveProjet.importe(zip("visite [2]; a=b.zip", "v.pvu"), parent);
        assertEquals("visite _2__ a_b", pvu.getParent().getFileName().toString());
        assertFalse(ArchiveProjet.cheminUtilisable(racine.resolve("a[1]")));
        assertTrue(ArchiveProjet.cheminUtilisable(Path.of("visites été (1)")));
    }
}
```

- [ ] **Step 2: vérifier qu'il échoue**

Run: `mvn -B -o test -Dtest=ArchiveProjetTest -Dskip.build.increment=true`
Expected: échec de compilation, `ArchiveProjet` introuvable

- [ ] **Step 3: écrire** `ArchiveProjet.java`

```java
package editeurpanovisu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Projet complet dans un ZIP : le .pvu, tous les fichiers qu'il cite et ses icônes importées.
 * Sans dépendance à JavaFX.
 *
 * @see <a href="https://github.com/llang57/editeurPanovisu/discussions/19">discussion #19</a>
 */
final class ArchiveProjet {

    /** Séparateurs du format .pvu : un dossier qui en contient rendrait le projet illisible. */
    private static final Pattern INTERDITS = Pattern.compile("[\\[\\];#=|<>]");
    private static final Pattern FACE_CUBE = Pattern.compile("(.*_)[fbudrl]");

    /** Texte du projet aux chemins relatifs, fichiers à placer dans le ZIP et fichiers absents du disque. */
    record Contenu(String texte, Map<String, Path> fichiers, Set<String> introuvables) {
    }

    private ArchiveProjet() {
    }

    /** @param texte projet aux chemins absolus */
    static Contenu prepare(String texte) {
        Map<String, Path> fichiers = new LinkedHashMap<>();
        Set<String> introuvables = new TreeSet<>();
        Set<String> pris = new HashSet<>();
        Map<String, String> dejaPlaces = new HashMap<>();
        String relatif = ReferencesProjet.transforme(texte, (categorie, chemin)
                -> dejaPlaces.computeIfAbsent(categorie + '\n' + chemin, cle -> {
                    Path fichier;
                    try {
                        fichier = Path.of(chemin).toAbsolutePath().normalize();
                    } catch (InvalidPathException ex) {
                        introuvables.add(chemin);
                        return chemin;
                    }
                    if (!Files.isRegularFile(fichier)) {
                        introuvables.add(chemin);
                        return chemin;
                    }
                    List<Path> groupe = avecCompagnons(categorie, fichier);
                    String dossier = dossierLibre(categorie, groupe, pris);
                    for (Path membre : groupe) {
                        String entree = dossier + "/" + membre.getFileName();
                        pris.add(entree.toLowerCase(Locale.ROOT));
                        fichiers.put(entree, membre);
                    }
                    return dossier + "/" + fichier.getFileName();
                }));
        return new Contenu(relatif, fichiers, introuvables);
    }

    /** Fichiers que l'éditeur lit à côté du fichier cité, sans qu'ils figurent dans le projet. */
    private static List<Path> avecCompagnons(String categorie, Path fichier) {
        String nom = fichier.getFileName().toString();
        int point = nom.lastIndexOf('.');
        String base = point < 0 ? nom : nom.substring(0, point);
        String extension = point < 0 ? "" : nom.substring(point);
        List<String> noms = new ArrayList<>();
        if (categorie.equals(ReferencesProjet.PANOS)) {
            noms.add(base + "Vignette.jpg");
            var face = FACE_CUBE.matcher(base);
            if (face.matches()) {
                for (String suffixe : List.of("f", "b", "u", "d", "r", "l")) {
                    noms.add(face.group(1) + suffixe + extension);
                }
            }
        } else if (categorie.equals(ReferencesProjet.BARRE)) {
            noms.add(base + ".shp");
        }
        List<Path> groupe = new ArrayList<>(List.of(fichier));
        for (String compagnon : noms) {
            Path voisin = fichier.resolveSibling(compagnon);
            if (!compagnon.equals(nom) && Files.isRegularFile(voisin)) {
                groupe.add(voisin);
            }
        }
        return groupe;
    }

    /** « images », puis « images/2 »… : les homonymes gardent leur nom, que d'autres champs citent aussi. */
    private static String dossierLibre(String categorie, List<Path> groupe, Set<String> pris) {
        for (int i = 1;; i++) {
            String dossier = i == 1 ? categorie : categorie + "/" + i;
            if (groupe.stream().noneMatch(
                    f -> pris.contains((dossier + "/" + f.getFileName()).toLowerCase(Locale.ROOT)))) {
                return dossier;
            }
        }
    }

    /**
     * Écrit le ZIP ; un ZIP existant n'est remplacé qu'une fois le nouveau complet.
     *
     * @param dossierIcones dossier qui contient « icones/ », rempli par la bibliothèque d'icônes
     */
    static void exporte(Contenu contenu, String nomPvu, Path dossierIcones, Path zip) throws IOException {
        Path provisoire = Files.createTempFile(zip.toAbsolutePath().getParent(), "export", ".part");
        try {
            try (ZipOutputStream sortie = new ZipOutputStream(Files.newOutputStream(provisoire))) {
                // Les images sont déjà compressées : le niveau rapide suffit.
                sortie.setLevel(Deflater.BEST_SPEED);
                sortie.putNextEntry(new ZipEntry(nomPvu));
                sortie.write(contenu.texte().getBytes(StandardCharsets.UTF_8));
                sortie.closeEntry();
                for (Map.Entry<String, Path> fichier : contenu.fichiers().entrySet()) {
                    ajoute(sortie, fichier.getKey(), fichier.getValue());
                }
                try (Stream<Path> icones = Files.walk(dossierIcones)) {
                    for (Path icone : icones.filter(Files::isRegularFile).toList()) {
                        ajoute(sortie, dossierIcones.relativize(icone).toString().replace('\\', '/'), icone);
                    }
                }
            }
            Files.move(provisoire, zip, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(provisoire);
        }
    }

    private static void ajoute(ZipOutputStream sortie, String entree, Path fichier) throws IOException {
        sortie.putNextEntry(new ZipEntry(entree));
        Files.copy(fichier, sortie);
        sortie.closeEntry();
    }

    static boolean cheminUtilisable(Path dossier) {
        return !INTERDITS.matcher(dossier.toAbsolutePath().toString()).find();
    }

    /**
     * Extrait le projet dans un nouveau sous-dossier, qui porte le nom du ZIP.
     *
     * @return le fichier .pvu extrait
     * @throws IOException archive illisible, sans projet ou avec plusieurs, ou contenant un chemin interdit
     */
    static Path importe(Path zip, Path parent) throws IOException {
        try (var archive = new ZipFile(zip.toFile())) {
            Path dossier = nouveauDossier(zip, parent);
            Map<Path, ZipEntry> cibles = new LinkedHashMap<>();
            List<Path> projets = new ArrayList<>();
            for (ZipEntry entree : archive.stream().filter(e -> !e.isDirectory()).toList()) {
                Path cible = cible(dossier, entree.getName());
                cibles.put(cible, entree);
                if (entree.getName().toLowerCase(Locale.ROOT).endsWith(".pvu")) {
                    projets.add(cible);
                }
            }
            if (projets.size() != 1) {
                throw new IOException(zip.getFileName() + " : " + projets.size() + " .pvu");
            }
            Files.createDirectory(dossier);
            try {
                for (Map.Entry<Path, ZipEntry> e : cibles.entrySet()) {
                    Files.createDirectories(e.getKey().getParent());
                    try (InputStream entree = archive.getInputStream(e.getValue())) {
                        Files.copy(entree, e.getKey());
                    }
                }
            } catch (IOException | RuntimeException ex) {
                supprime(dossier);
                throw ex;
            }
            return projets.get(0);
        }
    }

    private static Path cible(Path dossier, String nom) throws IOException {
        try {
            Path cible = dossier.resolve(nom).normalize();
            if (cible.startsWith(dossier) && !cible.equals(dossier)) {
                return cible;
            }
        } catch (InvalidPathException ex) {
            // Refusé ci-dessous, comme un chemin qui sort du dossier.
        }
        throw new IOException(nom);
    }

    private static Path nouveauDossier(Path zip, Path parent) {
        String nom = INTERDITS.matcher(zip.getFileName().toString().replaceFirst("(?i)\\.zip$", ""))
                .replaceAll("_").replaceFirst("[. ]+$", "");
        if (nom.isBlank()) {
            nom = "projet";
        }
        Path base = parent.toAbsolutePath().normalize();
        Path dossier = base.resolve(nom);
        for (int i = 2; Files.exists(dossier); i++) {
            dossier = base.resolve(nom + "-" + i);
        }
        return dossier;
    }

    /** Efface un dossier créé par l'éditeur : import interrompu ou icônes provisoires. */
    static void supprime(Path dossier) throws IOException {
        try (Stream<Path> contenu = Files.walk(dossier)) {
            for (Path chemin : contenu.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(chemin);
            }
        }
    }
}
```

- [ ] **Step 4: vérifier que le test passe**

Run: `mvn -B -o test -Dtest=ArchiveProjetTest -Dskip.build.increment=true`
Expected: `Tests run: 6, Failures: 0`

- [ ] **Step 5: ajouter le menu et l'export** dans `src/editeurpanovisu/EditeurPanovisu.java`

**Import (`Path`)**

Remplacer :

```java
import java.nio.file.Files;
```

par :

```java
import java.nio.file.Files;
import java.nio.file.Path;
```

**Champ**

Remplacer :

```java
    private static MenuItem mniSauveSousProjet;
```

par :

```java
    private static MenuItem mniSauveSousProjet;
    private static MenuItem mniExporteProjet;
```

**Menu Projets**

Remplacer :

```java
        mnuProjet.getItems().add(mniSauveSousProjet);
```

par :

```java
        mnuProjet.getItems().add(mniSauveSousProjet);
        mniExporteProjet = new MenuItem(rbLocalisation.getString("exporterProjet"));
        mniExporteProjet.setDisable(true);
        mniExporteProjet.setOnAction((e) -> exporterProjet());
        mnuProjet.getItems().add(mniExporteProjet);
```

**Activation, aux trois endroits où « Enregistrer sous » est activé** (3 occurrences, toutes à remplacer)

Remplacer :

```java
mniSauveSousProjet.setDisable(false);
```

par :

```java
mniSauveSousProjet.setDisable(false);
                mniExporteProjet.setDisable(false);
```

**Nouvelles méthodes, avant `aideapropos()`**

Remplacer :

```java
    /**
     *
     */
    private static void aideapropos() {
```

par :

```java
    /** Exporte le projet ouvert, tel qu'il est à l'écran, sans l'enregistrer ni le modifier. */
    private static void exporterProjet() {
        ArchiveProjet.Contenu contenu = ArchiveProjet.prepare(contenuProjet());
        if (!contenu.introuvables().isEmpty()
                && affiche(AlertType.CONFIRMATION, rbLocalisation.getString("main.exportFichiersAbsents") + "\n\n"
                        + listeCourte(contenu.introuvables())).filter(b -> b == ButtonType.OK).isEmpty()) {
            return;
        }
        String nom = fileProjet == null ? "projet" : fileProjet.getName().replaceFirst("(?i)\\.pvu$", "");
        FileChooser choix = new FileChooser();
        choix.setTitle(rbLocalisation.getString("exporterProjet"));
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("ZIP (*.zip)", "*.zip"));
        choix.setInitialDirectory(dossierDeDepart());
        choix.setInitialFileName(nom + ".zip");
        File zip = choix.showSaveDialog(getStPrincipal());
        if (zip == null) {
            return;
        }
        Map<TypeIcone, Set<String>> icones = iconesUtilisees();
        BibliothequeIcones bibliotheque = GestionnaireInterfaceController.getBibliothequeIcones();
        lanceTache(zip.getName(), () -> {
            Path provisoire = Files.createTempDirectory("panovisu-export");
            try {
                bibliotheque.copieVersProjet(provisoire, icones);
                ArchiveProjet.exporte(contenu, nom + ".pvu", provisoire, zip.toPath());
            } finally {
                ArchiveProjet.supprime(provisoire);
            }
            return zip;
        }, fichier -> affiche(AlertType.INFORMATION,
                rbLocalisation.getString("main.exportReussi") + "\n\n" + fichier.getAbsolutePath()),
                "main.exportErreur");
    }

    private static File dossierDeDepart() {
        File dossier = new File(bRepertSauveChoisi ? getStrRepertoireProjet() : getStrCurrentDir());
        return dossier.isDirectory() ? dossier : new File(System.getProperty("user.home"));
    }

    /** Exécute un travail long hors du fil JavaFX, l'interface étant bloquée derrière le panneau d'attente. */
    private static <T> void lanceTache(String nom, Callable<T> travail, Consumer<T> reussite, String cleErreur) {
        Task<T> tache = new Task<>() {
            @Override
            protected T call() throws Exception {
                return travail.call();
            }
        };
        tache.setOnSucceeded(e -> {
            bloqueInterface(false);
            reussite.accept(tache.getValue());
        });
        tache.setOnFailed(e -> {
            bloqueInterface(false);
            Logger.getLogger(EditeurPanovisu.class.getName()).log(Level.SEVERE, null, tache.getException());
            affiche(AlertType.ERROR, rbLocalisation.getString(cleErreur) + "\n\n"
                    + tache.getException().getMessage());
        });
        lblCharge.setText(nom);
        lblNiveaux.setText("");
        pbarAvanceChargement.setProgress(-1);
        bloqueInterface(true);
        Thread fil = new Thread(tache);
        fil.setDaemon(true);
        fil.start();
    }

    private static void bloqueInterface(boolean bloque) {
        getApAttends().setVisible(bloque);
        mbarPrincipal.setDisable(bloque);
        bbarPrincipal.setDisable(bloque);
        hbBarreBouton.setDisable(bloque);
        tpEnvironnement.setDisable(bloque);
    }

    /**
     *
     */
    private static void aideapropos() {
```

**Imports**

Remplacer :

```java
import java.util.logging.Level;
```

par :

```java
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.logging.Level;
```

- [ ] **Step 6: textes et aide**

Run: `python -X utf8 docs/superpowers/plans/2026-12-28-projets-portables-traductions.py 2`
Expected: aucune sortie ; 4 lignes ajoutées par fichier.

Dans `aide/aide.md`, après « Enregistrer le Projet Sous... » :

```markdown
- **Exporter le projet (ZIP)...** : réunit dans un seul fichier le projet et toutes les images qu'il utilise, où qu'elles soient rangées. Votre projet n'est pas modifié. Ne le confondez pas avec le ZIP de la visite, qui sert à la publier.
```

- [ ] **Step 7: tous les tests**

Run: `mvn -B -o test -Dskip.build.increment=true`
Expected: `BUILD SUCCESS`, 76 tests

- [ ] **Step 8: vérification manuelle**

1. Exporter un projet dont les images sont dans plusieurs dossiers : le ZIP contient `panos/`, `images/` et le `.pvu`.
2. Renommer une image, exporter : la liste s'affiche ; « Annuler » n'écrit rien.
3. Après l'export, le titre de la fenêtre et le `.pvu` d'origine sont inchangés.

- [ ] **Step 9: commit**

```bash
git add src/editeurpanovisu/ArchiveProjet.java src/test/java/editeurpanovisu/ArchiveProjetTest.java src/editeurpanovisu/EditeurPanovisu.java aide/aide.md
git diff --cached --stat   # ni build.num, ni project.properties, ni derniersprojets.cfg
git commit -m "feat(projet): exporter un projet complet en ZIP (#19)" -m "Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"
```

---

### Task 3: import ZIP

**Files:**
- Modify: `src/editeurpanovisu/EditeurPanovisu.java` (menu Projets, `importerProjet`)
- Modify: `src/editeurpanovisu/i18n/PanoVisu*.properties`, `aide/aide.md`

**Interfaces:**
- Consumes: `ArchiveProjet.importe`, `ArchiveProjet.cheminUtilisable`, `lanceTache`, `dossierDeDepart`, `affiche`, `projetChargeNom(String)`

- [ ] **Step 1: ajouter le menu et l'import** dans `src/editeurpanovisu/EditeurPanovisu.java`

**Menu Projets, sous « Exporter »**

Remplacer :

```java
        mnuProjet.getItems().add(mniExporteProjet);
```

par :

```java
        mnuProjet.getItems().add(mniExporteProjet);
        MenuItem mniImporteProjet = new MenuItem(rbLocalisation.getString("importerProjet"));
        mniImporteProjet.setOnAction((e) -> importerProjet());
        mnuProjet.getItems().add(mniImporteProjet);
```

**Nouvelle méthode, avant `dossierDeDepart()`**

Remplacer :

```java
    private static File dossierDeDepart() {
```

par :

```java
    /** Extrait un projet exporté dans un nouveau dossier, puis l'ouvre. */
    private static void importerProjet() {
        FileChooser choixZip = new FileChooser();
        choixZip.setTitle(rbLocalisation.getString("importerProjet"));
        choixZip.getExtensionFilters().add(new FileChooser.ExtensionFilter("ZIP (*.zip)", "*.zip"));
        choixZip.setInitialDirectory(dossierDeDepart());
        File zip = choixZip.showOpenDialog(getStPrincipal());
        if (zip == null) {
            return;
        }
        DirectoryChooser choixDossier = new DirectoryChooser();
        choixDossier.setTitle(rbLocalisation.getString("main.importChoixDossier"));
        choixDossier.setInitialDirectory(dossierDeDepart());
        File parent = choixDossier.showDialog(getStPrincipal());
        if (parent == null) {
            return;
        }
        if (!ArchiveProjet.cheminUtilisable(parent.toPath())) {
            affiche(AlertType.ERROR, rbLocalisation.getString("main.importDossierRefuse") + "\n\n" + parent);
            return;
        }
        lanceTache(zip.getName(), () -> ArchiveProjet.importe(zip.toPath(), parent.toPath()), pvu -> {
            try {
                projetChargeNom(pvu.toString());
            } catch (IOException | InterruptedException ex) {
                Logger.getLogger(EditeurPanovisu.class.getName()).log(Level.SEVERE, null, ex);
            }
        }, "main.importErreur");
    }

    private static File dossierDeDepart() {
```

- [ ] **Step 2: textes et aide**

Run: `python -X utf8 docs/superpowers/plans/2026-12-28-projets-portables-traductions.py 3`
Expected: aucune sortie ; 4 lignes ajoutées par fichier.

Dans `aide/aide.md`, après « Exporter le projet (ZIP)... » :

```markdown
- **Importer un projet (ZIP)...** : choisissez le ZIP, puis un dossier. Le projet est placé dans un nouveau sous-dossier et s'ouvre aussitôt.
```

- [ ] **Step 3: tous les tests**

Run: `mvn -B -o test -Dskip.build.increment=true`
Expected: `BUILD SUCCESS`, 76 tests

- [ ] **Step 4: vérification manuelle**

1. Renommer le dossier des images d'origine, importer le ZIP exporté à la tâche 2 : tout s'affiche, sans message.
2. Importer une seconde fois au même endroit : un dossier `…-2` est créé.
3. Importer le ZIP d'une visite publiée : message d'erreur, aucun dossier créé.
4. Avec un projet modifié non enregistré, importer : la question d'enregistrement habituelle apparaît.
5. Générer la visite du projet importé et l'ouvrir dans un navigateur.

- [ ] **Step 5: commit**

```bash
git add src/editeurpanovisu/EditeurPanovisu.java aide/aide.md
git diff --cached --stat   # ni build.num, ni project.properties, ni derniersprojets.cfg
git commit -m "feat(projet): importer un projet ZIP (#19)" -m "Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"
```
