# Import d'icônes personnalisées — plan d'implémentation

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** un bouton « Importer… » pour les icônes de hotspots et de boussole ; les icônes importées suivent le projet et la visite générée.

**Architecture:** `BibliothequeIcones` (sans JavaFX) importe, cherche et copie les icônes. `GrilleIcones` remplace les quatre listes d'icônes figées par une grille extensible. `GestionnaireInterfaceController` et `EditeurPanovisu` ne construisent plus de chemins `theme/…` : ils interrogent la bibliothèque.

**Tech Stack:** Java 25 (`--enable-preview`), JavaFX 19, ImageIO, Thumbnailator 0.4.20 (déjà présent), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-28-import-icones-design.md`

## Global Constraints

- Aucun changement du format `.pvu` : seuls des noms de fichiers y sont écrits.
- Bibliothèque : `<user.home>/.panovisu/icones/{hotspots,photos,html,boussoles}` ; copie du projet : `<dossier du .pvu>/icones/…`.
- PNG pour tous, GIF pour les hotspots seulement ; côté maximal 256 px (hotspot), 512 px (boussole).
- Icônes par défaut : `hotspot.png`, `photo2.png`, `html1.png`, `rose3.png`.
- Fichiers sources en UTF-8 et CRLF ; `PanoVisu_fr.properties` en ASCII avec échappements `\uXXXX`.
- Commandes : `mvn -B -o … -Dskip.build.increment=true`. Ne pas commiter `build.num`, `derniersprojets.cfg` ni les numéros de build.
- Travailler sur la branche `feat/import-icones`. Les numéros de ligne valent pour le commit `27072a4f`.

## Review Focus

- `.pvu` reçu d'un tiers avec `styleHotspots=../../x.png` : aucun fichier hors des dossiers d'icônes ne doit être lu. Test `defaut` (Task 1).
- Projet ouvert sans l'icône : `chargeBarre` appelle `getPixelReader()` sur l'image, qui échouerait. Test `iconeAbsenteRemplacee` (Task 2).
- Boussole : le filtre actuel n'accepte que les noms contenant « rose » ; il ne doit pas s'appliquer aux icônes importées (Task 2).
- GIF importé puis exporté : la copie lit aujourd'hui `theme/hotspots` en dur (Task 3).
- `setTemplate` est appelé hors du fil JavaFX : pas d'`Alert` à cet endroit (Tasks 2 et 3).
- « Enregistrer sous » dans un autre dossier : `icones/` doit y être copié aussi (Task 3, vérification manuelle).

---

### Task 1: `BibliothequeIcones`

**Files:**
- Create: `src/editeurpanovisu/TypeIcone.java`
- Create: `src/editeurpanovisu/BibliothequeIcones.java`
- Test: `src/test/java/editeurpanovisu/BibliothequeIconesTest.java`

**Interfaces:**
- Produces :
  - `enum TypeIcone { PANORAMIQUE, PHOTO, HTML, BOUSSOLE }`, champs `dossier`, `nomDefaut`, `tailleMax`, `accepteGif`
  - `BibliothequeIcones(Path theme, Path bibliotheque)`
  - `String importe(TypeIcone, Path) throws IOException`
  - `Optional<Path> trouve(TypeIcone, String)`, `Path trouveOuDefaut(TypeIcone, String)`
  - `List<String> importees(TypeIcone) throws IOException`
  - `void copieVersProjet(Path, Map<TypeIcone, ? extends Collection<String>>) throws IOException`
  - `void recupereDuProjet(Path) throws IOException`

- [ ] **Step 1: écrire le test** `BibliothequeIconesTest.java`

```java
package editeurpanovisu;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Bibliothèque d'icônes importées")
class BibliothequeIconesTest {

    @TempDir
    Path racine;
    private Path theme;
    private Path biblio;
    private BibliothequeIcones icones;

    @BeforeEach
    void prepare() throws IOException {
        theme = racine.resolve("theme");
        biblio = racine.resolve("biblio");
        for (TypeIcone t : TypeIcone.values()) {
            image(theme.resolve(t.dossier).resolve(t.nomDefaut), "png", 32, 0xFF00FF00);
        }
        icones = new BibliothequeIcones(theme, biblio);
    }

    private static Path image(Path fichier, String format, int cote, int couleur) throws IOException {
        Files.createDirectories(fichier.getParent());
        BufferedImage img = new BufferedImage(cote, cote / 2, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, couleur);
        assertTrue(ImageIO.write(img, format, fichier.toFile()));
        return fichier;
    }

    @Test
    @DisplayName("import : nom sûr, contenu identique, icône retrouvée")
    void importeEtRetrouve() throws IOException {
        Path source = image(racine.resolve("Étoile du; Nord.png"), "png", 64, 0xFFFF0000);
        String nom = icones.importe(TypeIcone.PANORAMIQUE, source);
        assertTrue(nom.matches("Etoile-du-Nord-[0-9a-f]{8}\\.png"), nom);
        assertArrayEquals(Files.readAllBytes(source),
                Files.readAllBytes(icones.trouve(TypeIcone.PANORAMIQUE, nom).orElseThrow()));
        assertEquals(List.of(nom), icones.importees(TypeIcone.PANORAMIQUE));
    }

    @Test
    @DisplayName("même nom : même contenu sans doublon, contenu différent sans écrasement")
    void homonymes() throws IOException {
        Path a = image(racine.resolve("a/etoile.png"), "png", 64, 0xFFFF0000);
        Path b = image(racine.resolve("b/etoile.png"), "png", 64, 0xFF0000FF);
        String nomA = icones.importe(TypeIcone.HTML, a);
        assertEquals(nomA, icones.importe(TypeIcone.HTML, a));
        assertNotEquals(nomA, icones.importe(TypeIcone.HTML, b));
        assertEquals(2, icones.importees(TypeIcone.HTML).size());
    }

    @Test
    @DisplayName("PNG trop grand : réduit en gardant proportions et transparence")
    void reduit() throws IOException {
        Path source = image(racine.resolve("grand.png"), "png", 1024, 0xFFFF0000);
        BufferedImage hs = ImageIO.read(icones.trouve(TypeIcone.PHOTO,
                icones.importe(TypeIcone.PHOTO, source)).orElseThrow().toFile());
        assertEquals(256, hs.getWidth());
        assertEquals(128, hs.getHeight());
        assertTrue(hs.getColorModel().hasAlpha());
        BufferedImage rose = ImageIO.read(icones.trouve(TypeIcone.BOUSSOLE,
                icones.importe(TypeIcone.BOUSSOLE, source)).orElseThrow().toFile());
        assertEquals(512, rose.getWidth());
    }

    @Test
    @DisplayName("GIF : accepté pour un hotspot, refusé pour la boussole")
    void gif() throws IOException {
        Path source = image(racine.resolve("anime.gif"), "gif", 64, 0xFFFF0000);
        assertTrue(icones.importe(TypeIcone.PHOTO, source).endsWith(".gif"));
        assertThrows(IOException.class, () -> icones.importe(TypeIcone.BOUSSOLE, source));
    }

    @Test
    @DisplayName("fichier illisible ou faux PNG : refusé, bibliothèque inchangée")
    void illisible() throws IOException {
        Path texte = Files.writeString(racine.resolve("faux.png"), "pas une image");
        Path jpeg = racine.resolve("jpeg.png");
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "jpg", jpeg.toFile());
        assertThrows(IOException.class, () -> icones.importe(TypeIcone.PANORAMIQUE, texte));
        assertThrows(IOException.class, () -> icones.importe(TypeIcone.PANORAMIQUE, jpeg));
        assertFalse(Files.exists(biblio));
    }

    @Test
    @DisplayName("introuvable ou chemin suspect : icône par défaut")
    void defaut() throws IOException {
        image(racine.resolve("secret.png"), "png", 8, 0xFFFF0000);
        for (String nom : new String[] {null, "", "absente.png", "../../secret.png", "..\\..\\secret.png"}) {
            assertEquals(Optional.empty(), icones.trouve(TypeIcone.BOUSSOLE, nom));
            assertEquals(theme.resolve("boussoles/rose3.png"), icones.trouveOuDefaut(TypeIcone.BOUSSOLE, nom));
        }
    }

    @Test
    @DisplayName("un hotspot photo retrouve une icône rangée avec les panoramiques")
    void repliPanoramique() {
        assertEquals(theme.resolve("hotspots/hotspot.png"),
                icones.trouve(TypeIcone.PHOTO, "hotspot.png").orElseThrow());
        assertEquals(Optional.empty(), icones.trouve(TypeIcone.BOUSSOLE, "hotspot.png"));
    }

    @Test
    @DisplayName("projet déplacé : seules les icônes importées utilisées suivent")
    void allerRetourProjet() throws IOException {
        String utilisee = icones.importe(TypeIcone.PANORAMIQUE, image(racine.resolve("u.png"), "png", 64, 1));
        icones.importe(TypeIcone.PANORAMIQUE, image(racine.resolve("inutile.png"), "png", 64, 2));
        Path projet = Files.createDirectories(racine.resolve("projet"));
        icones.copieVersProjet(projet, Map.of(TypeIcone.PANORAMIQUE, Set.of(utilisee, "hotspot.png", "absente.png")));
        Files.writeString(projet.resolve("icones/hotspots/intrus.exe"), "x");

        BibliothequeIcones autrePoste = new BibliothequeIcones(theme, racine.resolve("biblio2"));
        assertTrue(autrePoste.trouve(TypeIcone.PANORAMIQUE, utilisee).isEmpty());
        autrePoste.recupereDuProjet(projet);
        assertEquals(List.of(utilisee), autrePoste.importees(TypeIcone.PANORAMIQUE));
    }

    @Test
    @DisplayName("projet sans icône importée : aucun dossier créé, ouverture sans erreur")
    void projetSansIcone() throws IOException {
        Path projet = Files.createDirectories(racine.resolve("projet"));
        icones.copieVersProjet(projet, Map.of(TypeIcone.HTML, List.of("html1.png")));
        icones.recupereDuProjet(projet);
        assertFalse(Files.exists(projet.resolve("icones")));
        assertFalse(Files.exists(biblio));
    }
}
```

- [ ] **Step 2: constater l'échec** — `mvn -B -o test -Dskip.build.increment=true -Dtest=BibliothequeIconesTest` ; Expected: échec de compilation, `TypeIcone` absent.

- [ ] **Step 3: écrire `TypeIcone.java`**

```java
package editeurpanovisu;

/** Familles d'icônes personnalisables ; {@code dossier} vaut dans theme/, la bibliothèque et le projet. */
enum TypeIcone {
    PANORAMIQUE("hotspots", "hotspot.png", 256, true),
    PHOTO("photos", "photo2.png", 256, true),
    HTML("html", "html1.png", 256, true),
    BOUSSOLE("boussoles", "rose3.png", 512, false);

    final String dossier;
    final String nomDefaut;
    final int tailleMax;
    final boolean accepteGif;

    TypeIcone(String dossier, String nomDefaut, int tailleMax, boolean accepteGif) {
        this.dossier = dossier;
        this.nomDefaut = nomDefaut;
        this.tailleMax = tailleMax;
        this.accepteGif = accepteGif;
    }
}
```

- [ ] **Step 4: écrire `BibliothequeIcones.java`**

```java
package editeurpanovisu;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.coobird.thumbnailator.Thumbnails;

/**
 * Icônes livrées avec l'application (theme/) et icônes importées par l'utilisateur (bibliothèque).
 * Sans dépendance à JavaFX.
 *
 * @see <a href="https://github.com/llang57/editeurPanovisu/discussions/13">discussion #13</a>
 */
final class BibliothequeIcones {

    /** Dossier des icônes importées, à côté du fichier .pvu. */
    static final String DOSSIER_PROJET = "icones";

    private static final String NOM_IMPORTE = "[A-Za-z0-9_-]+-[0-9a-f]{8}\\.(png|gif)";

    private final Path theme;
    private final Path bibliotheque;

    BibliothequeIcones(Path theme, Path bibliotheque) {
        this.theme = theme;
        this.bibliotheque = bibliotheque;
    }

    /**
     * Copie une image dans la bibliothèque, réduite si besoin.
     *
     * @return nom de l'icône, dérivé du nom et du contenu du fichier
     * @throws IOException fichier illisible ou format refusé ; la bibliothèque est inchangée
     */
    String importe(TypeIcone type, Path source) throws IOException {
        String format = format(source);
        if (!format.equals("png") && !(format.equals("gif") && type.accepteGif)) {
            throw new IOException("Format non accepté : " + source.getFileName());
        }
        BufferedImage image = ImageIO.read(source.toFile());
        if (image == null) {
            throw new IOException("Image illisible : " + source.getFileName());
        }
        byte[] contenu = Files.readAllBytes(source);
        String nom = nomPropre(source) + "-" + empreinte(contenu) + "." + format;
        Path cible = bibliotheque.resolve(type.dossier).resolve(nom);
        if (Files.exists(cible)) {
            return nom;
        }
        Files.createDirectories(cible.getParent());
        if (format.equals("png") && Math.max(image.getWidth(), image.getHeight()) > type.tailleMax) {
            BufferedImage reduite = Thumbnails.of(image).size(type.tailleMax, type.tailleMax)
                    .imageType(BufferedImage.TYPE_INT_ARGB).asBufferedImage();
            ImageIO.write(reduite, "png", cible.toFile());
        } else {
            Files.write(cible, contenu);
        }
        return nom;
    }

    /**
     * Cherche une icône dans theme/, puis dans la bibliothèque. Les hotspots photo et HTML sont
     * aussi cherchés parmi les icônes panoramiques, seul dossier que lisaient les versions ≤ 3.4.20.
     */
    Optional<Path> trouve(TypeIcone type, String nom) {
        if (nom == null || nom.isBlank() || nom.contains("/") || nom.contains("\\") || nom.contains(":")) {
            return Optional.empty();
        }
        for (Path racine : List.of(theme, bibliotheque)) {
            Path fichier = racine.resolve(type.dossier).resolve(nom);
            if (Files.isRegularFile(fichier)) {
                return Optional.of(fichier);
            }
        }
        return type == TypeIcone.PHOTO || type == TypeIcone.HTML
                ? trouve(TypeIcone.PANORAMIQUE, nom) : Optional.empty();
    }

    /** Fichier de l'icône, ou de l'icône par défaut du type si elle est introuvable. */
    Path trouveOuDefaut(TypeIcone type, String nom) {
        return trouve(type, nom).orElse(theme.resolve(type.dossier).resolve(type.nomDefaut));
    }

    /** Noms des icônes importées d'un type, triés. */
    List<String> importees(TypeIcone type) throws IOException {
        return nomsImportes(bibliotheque.resolve(type.dossier));
    }

    /** Copie à côté du projet les icônes importées qu'il utilise ; celles de theme/ sont ignorées. */
    void copieVersProjet(Path dossierProjet, Map<TypeIcone, ? extends Collection<String>> utilisees)
            throws IOException {
        for (var entree : utilisees.entrySet()) {
            for (String nom : entree.getValue()) {
                Optional<Path> fichier = trouve(entree.getKey(), nom).filter(f -> f.startsWith(bibliotheque));
                if (fichier.isPresent()) {
                    copieSiAbsente(fichier.get(), dossierProjet.resolve(DOSSIER_PROJET)
                            .resolve(bibliotheque.relativize(fichier.get())));
                }
            }
        }
    }

    /** Ajoute à la bibliothèque les icônes d'un projet venu d'un autre poste. */
    void recupereDuProjet(Path dossierProjet) throws IOException {
        for (TypeIcone type : TypeIcone.values()) {
            Path dossier = dossierProjet.resolve(DOSSIER_PROJET).resolve(type.dossier);
            for (String nom : nomsImportes(dossier)) {
                copieSiAbsente(dossier.resolve(nom), bibliotheque.resolve(type.dossier).resolve(nom));
            }
        }
    }

    private static void copieSiAbsente(Path source, Path cible) throws IOException {
        if (!Files.exists(cible)) {
            Files.createDirectories(cible.getParent());
            Files.copy(source, cible);
        }
    }

    private static List<String> nomsImportes(Path dossier) throws IOException {
        if (!Files.isDirectory(dossier)) {
            return List.of();
        }
        try (Stream<Path> fichiers = Files.list(dossier)) {
            return fichiers.filter(Files::isRegularFile).map(f -> f.getFileName().toString())
                    .filter(n -> n.matches(NOM_IMPORTE)).sorted().toList();
        }
    }

    /** Format réel du fichier, lu dans son contenu et non dans son extension ; vide si inconnu. */
    private static String format(Path source) throws IOException {
        try (ImageInputStream flux = ImageIO.createImageInputStream(source.toFile())) {
            Iterator<ImageReader> lecteurs = flux == null ? null : ImageIO.getImageReaders(flux);
            return lecteurs != null && lecteurs.hasNext()
                    ? lecteurs.next().getFormatName().toLowerCase(Locale.ROOT) : "";
        }
    }

    /** Nom sans accent ni ponctuation : « : » et « ; » sont des séparateurs du format .pvu. */
    private static String nomPropre(Path source) {
        String nom = source.getFileName().toString().replaceFirst("\\.[^.]*$", "");
        nom = Normalizer.normalize(nom, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replaceAll("[^A-Za-z0-9_-]+", "-").replaceAll("^-+|-+$", "");
        return nom.isEmpty() ? "icone" : nom.substring(0, Math.min(40, nom.length()));
    }

    private static String empreinte(byte[] contenu) {
        try {
            byte[] sha = MessageDigest.getInstance("SHA-256").digest(contenu);
            return HexFormat.of().formatHex(sha, 0, 4);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
```

- [ ] **Step 5: constater le succès** — même commande ; Expected: `Tests run: 9, Failures: 0, Errors: 0`.

- [ ] **Step 6: commit** — `feat(icones): bibliotheque d'icones importees (#13)`

### Task 2: boutons « Importer… » dans *Modèle d'Interface*

**Files:**
- Create: `src/editeurpanovisu/GrilleIcones.java`
- Modify: `src/editeurpanovisu/GestionnaireInterfaceController.java` (`chargeBarre` 3198-3257, `afficheBoussole` 3807, listes 5920-5948, `setTemplate` 6388-6405 et 6677, `afficheTemplate` 8157-8182, panneaux 8953-9046, 9149-9234, 9337-9422, 9982-10022, couleur 11343-11361 et équivalents photo/HTML)
- Modify: `src/editeurpanovisu/i18n/PanoVisu*.properties` (6 fichiers)
- Test: `src/test/java/editeurpanovisu/GrilleIconesTest.java`, `src/test/java/editeurpanovisu/IconesModeleInterfaceTest.java`

**Interfaces:**
- Consumes : Task 1.
- Produces :
  - `GrilleIcones(int colonnes, double pas, double hauteurIcone, Consumer<String> auChoix)`, `void ajoute(String, Path)`, `Set<String> getNoms()`
  - dans `GestionnaireInterfaceController` : `static BibliothequeIcones getBibliothequeIcones()`, `static void signaleIconeManquante(String)`, `static Set<String> videIconesManquantes()`, `void rafraichitIconesImportees()`

- [ ] **Step 1: écrire `GrilleIconesTest.java`**

```java
package editeurpanovisu;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Sans affichage, le test est ignoré plutôt qu'en échec (même motif que SuppressionImageTest). */
@DisplayName("Grille d'icônes")
class GrilleIconesTest {

    @BeforeAll
    static void demarreJavaFX() {
        boolean pret;
        try {
            CountDownLatch demarre = new CountDownLatch(1);
            Platform.startup(demarre::countDown);
            pret = demarre.await(15, TimeUnit.SECONDS);
        } catch (IllegalStateException dejaDemarre) {
            pret = true;
        } catch (Throwable indisponible) {
            pret = false;
        }
        assumeTrue(pret, "toolkit JavaFX indisponible — test ignoré");
    }

    @Test
    @DisplayName("placement en lignes, sans doublon, clic transmis")
    void ajouteEtChoisit() {
        List<String> choisies = new ArrayList<>();
        GrilleIcones grille = new GrilleIcones(2, 50, 30, choisies::add);
        for (String nom : List.of("a.png", "b.png", "a.png", "c.png")) {
            grille.ajoute(nom, Path.of("theme/hotspots/hotspot.png").toAbsolutePath());
        }
        assertEquals(Set.of("a.png", "b.png", "c.png"), grille.getNoms());
        assertEquals(3, grille.getChildren().size());
        assertEquals(5, grille.getChildren().get(2).getLayoutX());
        assertEquals(55, grille.getChildren().get(2).getLayoutY());
        assertEquals(110, grille.getPrefHeight());
        grille.getChildren().get(1).getOnMouseClicked().handle(null);
        assertEquals(List.of("b.png"), choisies);
    }
}
```

- [ ] **Step 2: écrire `IconesModeleInterfaceTest.java`**

```java
package editeurpanovisu;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Un projet dont une icône manque s'ouvre avec l'icône par défaut et le signale. */
@DisplayName("Modèle d'interface — icônes introuvables")
class IconesModeleInterfaceTest {

    @BeforeAll
    static void demarreJavaFX() {
        boolean pret;
        try {
            CountDownLatch demarre = new CountDownLatch(1);
            Platform.startup(demarre::countDown);
            pret = demarre.await(15, TimeUnit.SECONDS);
        } catch (IllegalStateException dejaDemarre) {
            pret = true;
        } catch (Throwable indisponible) {
            pret = false;
        }
        assumeTrue(pret, "toolkit JavaFX indisponible — test ignoré");
        // Dossier courant de Surefire : la racine du projet, qui contient theme/.
        EditeurPanovisu.setStrRepertAppli(new java.io.File("").getAbsolutePath());
    }

    @Test
    @DisplayName("icône absente : remplacée par celle par défaut et signalée une fois")
    void iconeAbsenteRemplacee() {
        GestionnaireInterfaceController.videIconesManquantes();
        GestionnaireInterfaceController gi = new GestionnaireInterfaceController();
        gi.setTemplate(List.of("styleHotspots=absente-00000000.png", "styleHotspotImages=absente-00000000.png",
                "styleHotspotHTML=html1.png", "imageBoussole=../x.png"));
        assertEquals("hotspot.png", gi.getStrStyleHotSpots());
        assertEquals("photo2.png", gi.getStrStyleHotSpotImages());
        assertEquals("html1.png", gi.getStrStyleHotSpotHTML());
        assertEquals("rose3.png", gi.getStrImageBoussole());
        assertEquals("png", GestionnaireInterfaceController.strTypeHS);
        assertEquals(Set.of("absente-00000000.png", "../x.png"), GestionnaireInterfaceController.videIconesManquantes());
        assertEquals(Set.of(), GestionnaireInterfaceController.videIconesManquantes());
    }
}
```

- [ ] **Step 3: constater l'échec** — `mvn -B -o test -Dskip.build.increment=true -Dtest='GrilleIconesTest,IconesModeleInterfaceTest'` ; Expected: échec de compilation.

- [ ] **Step 4: écrire `GrilleIcones.java`**

```java
package editeurpanovisu;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

/** Grille d'icônes cliquables, à laquelle on peut ajouter une icône après sa création. */
final class GrilleIcones extends Pane {

    private final int colonnes;
    private final double pas;
    private final double hauteurIcone;
    private final Consumer<String> auChoix;
    private final Set<String> noms = new LinkedHashSet<>();

    /**
     * @param colonnes     nombre d'icônes par ligne
     * @param pas          distance en pixels entre deux icônes
     * @param hauteurIcone hauteur d'affichage d'une icône
     * @param auChoix      reçoit le nom de l'icône cliquée
     */
    GrilleIcones(int colonnes, double pas, double hauteurIcone, Consumer<String> auChoix) {
        this.colonnes = colonnes;
        this.pas = pas;
        this.hauteurIcone = hauteurIcone;
        this.auChoix = auChoix;
    }

    /** Ajoute une icône en fin de grille ; sans effet si elle y est déjà. */
    void ajoute(String nom, Path fichier) {
        if (!noms.add(nom)) {
            return;
        }
        int rang = noms.size() - 1;
        Pane caseIcone = new Pane(new ImageView(
                new Image(fichier.toUri().toString(), 0, hauteurIcone, true, true, true)));
        caseIcone.setPickOnBounds(true);
        caseIcone.setPrefSize(pas, pas);
        caseIcone.setLayoutX(5 + (rang % colonnes) * pas);
        caseIcone.setLayoutY(5 + (rang / colonnes) * pas);
        caseIcone.setOnMouseClicked(e -> auChoix.accept(nom));
        getChildren().add(caseIcone);
        setPrefHeight(10 + (rang / colonnes + 1) * pas);
    }

    Set<String> getNoms() {
        return Set.copyOf(noms);
    }
}
```

- [ ] **Step 5: accès à la bibliothèque et icônes manquantes** — ajouter à `GestionnaireInterfaceController`, avec les imports `java.nio.file.Path`, `java.util.Collections`, `java.util.LinkedHashSet`, `java.util.Set`, `java.util.function.Consumer` et `javafx.scene.control.Alert.AlertType` s'ils manquent :

```java
    private static BibliothequeIcones bibliothequeIcones;
    /** Rempli pendant l'ouverture d'un projet, hors du fil JavaFX. */
    private static final Set<String> ICONES_MANQUANTES = Collections.synchronizedSet(new LinkedHashSet<>());

    private GrilleIcones grillePano;
    private GrilleIcones grillePhoto;
    private GrilleIcones grilleHTML;
    private GrilleIcones grilleBoussole;

    static synchronized BibliothequeIcones getBibliothequeIcones() {
        if (bibliothequeIcones == null) {
            bibliothequeIcones = new BibliothequeIcones(Path.of(getStrRepertAppli(), "theme"),
                    Path.of(System.getProperty("user.home"), ".panovisu", "icones"));
        }
        return bibliothequeIcones;
    }

    static void signaleIconeManquante(String nom) {
        ICONES_MANQUANTES.add(nom);
    }

    /** Rend les noms signalés depuis le dernier appel, puis les oublie. */
    static Set<String> videIconesManquantes() {
        synchronized (ICONES_MANQUANTES) {
            Set<String> noms = Set.copyOf(ICONES_MANQUANTES);
            ICONES_MANQUANTES.clear();
            return noms;
        }
    }

    /** Nom à utiliser pour une icône lue dans un modèle : le sien, ou celui par défaut si elle manque. */
    private static String nomIconeDisponible(TypeIcone type, String nom) {
        if (getBibliothequeIcones().trouve(type, nom).isPresent()) {
            return nom;
        }
        signaleIconeManquante(nom);
        return type.nomDefaut;
    }

    private static String urlIcone(TypeIcone type, String nom) {
        return getBibliothequeIcones().trouveOuDefaut(type, nom).toUri().toString();
    }
```

- [ ] **Step 6: `setTemplate`** — remplacer les quatre cas :

```java
                    case "styleHotspots":
                        strNomfichierHS = nomIconeDisponible(TypeIcone.PANORAMIQUE, strValeur);
                        strTypeHS = strNomfichierHS.substring(strNomfichierHS.length() - 3).toLowerCase();
                        setStrStyleHotSpots(strNomfichierHS);
                        break;
                    case "styleHotspotImages":
                        strNomfichierHSImage = nomIconeDisponible(TypeIcone.PHOTO, strValeur);
                        strTypeHSImage = strNomfichierHSImage.substring(strNomfichierHSImage.length() - 3).toLowerCase();
                        setStrStyleHotSpotImages(strNomfichierHSImage);
                        break;
                    case "styleHotspotHTML":
                        strNomfichierHSHTML = nomIconeDisponible(TypeIcone.HTML, strValeur);
                        strTypeHSHTML = strNomfichierHSHTML.substring(strNomfichierHSHTML.length() - 3).toLowerCase();
                        setStrStyleHotSpotHTML(strNomfichierHSHTML);
                        break;
```

```java
                    case "imageBoussole":
                        setStrImageBoussole(nomIconeDisponible(TypeIcone.BOUSSOLE, strValeur));
                        break;
```

- [ ] **Step 7: chemins** — dans tout le fichier, remplacer chaque construction de chemin d'icône ; le nom passé reste le même :

| Avant | Après |
|---|---|
| `"file:" + strRepertHotSpots + File.separator + X` | `urlIcone(TypeIcone.PANORAMIQUE, X)` |
| `"file:" + strRepertHotSpotsPhoto + File.separator + X` | `urlIcone(TypeIcone.PHOTO, X)` |
| `"file:" + strRepertHotSpotsHTML + File.separator + X` | `urlIcone(TypeIcone.HTML, X)` |
| `"file:" + strRepertBoussoles + File.separator + X` | `urlIcone(TypeIcone.BOUSSOLE, X)` |

  Contrôle : `grep -nE '"file:" \+ strRepert(HotSpots|HotSpotsPhoto|HotSpotsHTML|Boussoles) ' src/editeurpanovisu/GestionnaireInterfaceController.java` ne rend rien.

- [ ] **Step 8: un gestionnaire de choix par type** — transformer les quatre lambdas `paneFond.setOnMouseClicked` en méthodes privées, corps déplacé **sans autre changement** que le nom du paramètre :
  - lignes 8982-9026 → `private void choisitIconePano(String strNomImage)`
  - lignes 9171-9214 → `private void choisitIconePhoto(String strNomImage)`
  - lignes 9359-9402 → `private void choisitIconeHTML(String strNomHTML)`
  - boussole → `private void choisitBoussole(String strNomImage) { setStrImageBoussole(strNomImage); afficheBoussole(); }`

  Dans les trois premières, la variable capturée `strExtension` devient la première ligne : `String strExtension = strNomImage.substring(strNomImage.length() - 3);` (`strNomHTML` pour HTML).

- [ ] **Step 9: bouton d'import** — ajouter :

```java
    /** Bouton « Importer… » : ajoute le fichier choisi à la bibliothèque et à la grille, puis le sélectionne. */
    private Button creeBoutonImport(TypeIcone type, GrilleIcones grille, Consumer<String> auChoix) {
        Button btnImporte = new Button(rbLocalisation.getString("interface.importerIcone"));
        btnImporte.setOnAction(e -> {
            FileChooser fcIcone = new FileChooser();
            fcIcone.setTitle(rbLocalisation.getString("interface.importerIconeTitre"));
            fcIcone.getExtensionFilters().add(type.accepteGif
                    ? new FileChooser.ExtensionFilter("PNG, GIF", "*.png", "*.PNG", "*.gif", "*.GIF")
                    : new FileChooser.ExtensionFilter("PNG", "*.png", "*.PNG"));
            File fichier = fcIcone.showOpenDialog(getStPrincipal());
            if (fichier == null) {
                return;
            }
            try {
                String nom = getBibliothequeIcones().importe(type, fichier.toPath());
                grille.ajoute(nom, getBibliothequeIcones().trouveOuDefaut(type, nom));
                auChoix.accept(nom);
                setbDejaSauve(false);
                getStPrincipal().setTitle(getStPrincipal().getTitle().replace(" *", "") + " *");
            } catch (IOException ex) {
                Alert alert = new Alert(AlertType.ERROR);
                alert.initOwner(getStPrincipal());
                alert.setTitle(rbLocalisation.getString("interface.importerIconeTitre"));
                alert.setHeaderText(null);
                alert.setContentText(rbLocalisation.getString("interface.importerIconeErreur"));
                alert.showAndWait();
            }
        });
        return btnImporte;
    }

    /** Grille des icônes livrées puis importées d'un type. */
    private GrilleIcones creeGrille(TypeIcone type, int colonnes, double pas, double hauteurIcone,
            List<String> livrees, Consumer<String> auChoix) {
        GrilleIcones grille = new GrilleIcones(colonnes, pas, hauteurIcone, auChoix);
        livrees.forEach(nom -> grille.ajoute(nom, getBibliothequeIcones().trouveOuDefaut(type, nom)));
        ajouteImportees(type, grille);
        return grille;
    }

    private static void ajouteImportees(TypeIcone type, GrilleIcones grille) {
        if (grille == null) {
            return; // interface pas encore construite
        }
        try {
            for (String nom : getBibliothequeIcones().importees(type)) {
                grille.ajoute(nom, getBibliothequeIcones().trouveOuDefaut(type, nom));
            }
        } catch (IOException ex) {
            Logger.getLogger(GestionnaireInterfaceController.class.getName()).log(Level.WARNING, null, ex);
        }
    }

    /** À appeler après l'ouverture d'un projet, qui a pu enrichir la bibliothèque. */
    void rafraichitIconesImportees() {
        ajouteImportees(TypeIcone.PANORAMIQUE, grillePano);
        ajouteImportees(TypeIcone.PHOTO, grillePhoto);
        ajouteImportees(TypeIcone.HTML, grilleHTML);
        ajouteImportees(TypeIcone.BOUSSOLE, grilleBoussole);
    }
```

- [ ] **Step 10: brancher les trois panneaux de hotspots** — pour le panneau panoramique, supprimer `apIconesHS1Content`, `ivHotspots`, le calcul de lignes et la boucle, puis :

```java
        grillePano = creeGrille(TypeIcone.PANORAMIQUE, iIconesParLigne, 50, 30, strListeHotSpots, this::choisitIconePano);
        grillePano.setStyle("-fx-background-color: " + couleurFond + "; -fx-background-radius: 5px;");
        Button btnImportePano = creeBoutonImport(TypeIcone.PANORAMIQUE, grillePano, this::choisitIconePano);
        btnImportePano.setLayoutX(10);
        btnImportePano.setLayoutY(8);
        ScrollPane spIconesHS1 = new ScrollPane(grillePano);
        spIconesHS1.setLayoutX(10);
        spIconesHS1.setLayoutY(45);
        spIconesHS1.setPrefWidth(largeur - 20);
        spIconesHS1.setPrefHeight(165);
        spIconesHS1.setMaxHeight(165); // 45 + 165 = 210 : les contrôles suivants commencent à 220
```

  `apHotSpots1.getChildren().add(spIconesHS1)` devient `apHotSpots1.getChildren().addAll(btnImportePano, spIconesHS1)`.
  Photo : mêmes lignes avec `grillePhoto`, `TypeIcone.PHOTO`, `strListeHotSpotsPhoto`, `this::choisitIconePhoto`, `couleurFond2`, `btnImportePhoto`, `spIconesHS2`, `apHotSpots2`.
  HTML : avec `grilleHTML`, `TypeIcone.HTML`, `strListeHotSpotsHTML`, `this::choisitIconeHTML`, `couleurFond3`, `btnImporteHTML`, `spIconesHS3`, `apHotSpots3`.

- [ ] **Step 11: brancher la boussole** — remplacer la boucle et `yHS += 60;` par :

```java
        grilleBoussole = creeGrille(TypeIcone.BOUSSOLE, 4, 60, 50, strListeBoussoles, this::choisitBoussole);
        Button btnImporteBoussole = creeBoutonImport(TypeIcone.BOUSSOLE, grilleBoussole, this::choisitBoussole);
        btnImporteBoussole.setLayoutX(largeur - 110);
        btnImporteBoussole.setLayoutY(36);
        ScrollPane spBoussoles = new ScrollPane(grilleBoussole);
        spBoussoles.setLayoutX(80);
        spBoussoles.setLayoutY(66);
        spBoussoles.setPrefSize(270, 134); // deux lignes visibles, les six boussoles livrées
        spBoussoles.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        apBouss1.getChildren().addAll(btnImporteBoussole, spBoussoles);
        yHS = 205;
```

  Vérifier que `apBouss1` a la hauteur nécessaire : les contrôles suivants, placés d'après `yHS`, descendent de 25 px.

- [ ] **Step 12: i18n** — dans les 6 bundles, après `interface.choixImgBoussole`, en respectant l'encodage de chaque fichier :

| bundle | `interface.importerIcone` | `interface.importerIconeTitre` | `interface.importerIconeErreur` |
|---|---|---|---|
| défaut, `_en` | Import... | Import an icon | This file cannot be used. Choose a PNG image (or a GIF for hotspots). |
| `_fr` | Importer... | Importer une ic\u00f4ne | Ce fichier ne peut pas \u00eatre utilis\u00e9. Choisissez une image PNG (ou GIF pour les hotspots). |
| `_de` | Importieren... | Symbol importieren | Diese Datei kann nicht verwendet werden. Wählen Sie ein PNG-Bild (oder GIF für Hotspots). |
| `_es_ES` | Importar... | Importar un icono | No se puede usar este archivo. Elija una imagen PNG (o GIF para los hotspots). |
| `_pt` | Importar... | Importar um ícone | Este ficheiro não pode ser usado. Escolha uma imagem PNG (ou GIF para os hotspots). |

| bundle | `main.iconesManquantes` | `main.iconesNonCopiees` |
|---|---|---|
| défaut, `_en` | These icons were not found and have been replaced by the default icon: | The project is saved, but its imported icons could not be copied next to it. |
| `_fr` | Ces ic\u00f4nes sont introuvables et ont \u00e9t\u00e9 remplac\u00e9es par l'ic\u00f4ne par d\u00e9faut : | Le projet est enregistr\u00e9, mais ses ic\u00f4nes import\u00e9es n'ont pas pu \u00eatre copi\u00e9es \u00e0 c\u00f4t\u00e9. |
| `_de` | Diese Symbole wurden nicht gefunden und durch das Standardsymbol ersetzt: | Das Projekt ist gespeichert, aber die importierten Symbole konnten nicht daneben kopiert werden. |
| `_es_ES` | No se encontraron estos iconos y se han sustituido por el icono predeterminado: | El proyecto está guardado, pero no se pudieron copiar sus iconos importados junto a él. |
| `_pt` | Estes ícones não foram encontrados e foram substituídos pelo ícone predefinido: | O projeto foi guardado, mas não foi possível copiar os ícones importados para junto dele. |

- [ ] **Step 13: constater le succès** — `mvn -B -o test -Dskip.build.increment=true` ; Expected: aucun échec, 62 tests.

- [ ] **Step 14: contrôle visuel** — dans une copie isolée de `target/app-input`, afficher les quatre rubriques : bouton visible, aucune superposition, défilement utilisable, une icône importée sélectionnée.

- [ ] **Step 15: commit** — `feat(interface): importer ses icones de hotspots et de boussole (#13)`

### Task 3: projet, visite générée, icône d'un seul hotspot, aide

**Files:**
- Modify: `src/editeurpanovisu/EditeurPanovisu.java` (export 2292-2438, chargement 4462-4745, enregistrement 4929-4943, `reconstruireIconeHotspot` 7430, aperçus 7648, 7806, 7927, 8325, 8580, choix 8056-8096, fin d'ouverture 6275)
- Modify: `aide/aide.md`

**Interfaces:**
- Consumes : `GestionnaireInterfaceController.getBibliothequeIcones()`, `signaleIconeManquante`, `videIconesManquantes`, `rafraichitIconesImportees` ; méthodes de `BibliothequeIcones`.

- [ ] **Step 1: icônes utilisées par le projet** — ajouter, avec les imports `java.util.EnumMap`, `java.util.Set`, `java.util.TreeSet` s'ils manquent :

```java
    /** Noms des icônes dont dépend le projet : modèle d'interface et hotspots personnalisés. */
    private static Map<TypeIcone, Set<String>> iconesUtilisees() {
        Map<TypeIcone, Set<String>> noms = new EnumMap<>(TypeIcone.class);
        for (TypeIcone type : TypeIcone.values()) {
            noms.put(type, new TreeSet<>());
        }
        noms.get(TypeIcone.PANORAMIQUE).add(getGestionnaireInterface().getStrStyleHotSpots());
        noms.get(TypeIcone.PHOTO).add(getGestionnaireInterface().getStrStyleHotSpotImages());
        noms.get(TypeIcone.HTML).add(getGestionnaireInterface().getStrStyleHotSpotHTML());
        noms.get(TypeIcone.BOUSSOLE).add(getGestionnaireInterface().getStrImageBoussole());
        for (int i = 0; i < getiNombrePanoramiques(); i++) {
            Panoramique pano = getPanoramiquesProjet()[i];
            for (int j = 0; j < pano.getNombreHotspots(); j++) {
                ajouteNom(noms.get(TypeIcone.PANORAMIQUE), pano.getHotspot(j).getStrNomIconeSource());
            }
            for (int j = 0; j < pano.getNombreHotspotImage(); j++) {
                ajouteNom(noms.get(TypeIcone.PHOTO), pano.getHotspotImage(j).getStrNomIconeSource());
            }
            for (int j = 0; j < pano.getNombreHotspotHTML(); j++) {
                ajouteNom(noms.get(TypeIcone.HTML), pano.getHotspotHTML(j).getStrNomIconeSource());
            }
        }
        return noms;
    }

    private static void ajouteNom(Set<String> noms, String nom) {
        if (nom != null && !nom.isEmpty()) {
            noms.add(nom);
        }
    }
```

- [ ] **Step 2: enregistrement** — dans `sauveFichierProjet`, juste après l'écriture du `.pvu` et avant l'`Alert` de confirmation. Sauver, Sauver sous et la fermeture passent tous par cette méthode :

```java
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
```

- [ ] **Step 3: ouverture** — dans `projetCharge` et `projetChargeNom`, juste avant `taskAnalysePVU = tskAnalyseFichierPVU(strTexte);` :

```java
                    recupereIconesProjet();
```

```java
    /** Avant l'analyse du projet : ses icônes importées ailleurs rejoignent la bibliothèque. */
    private static void recupereIconesProjet() {
        GestionnaireInterfaceController.videIconesManquantes();
        try {
            GestionnaireInterfaceController.getBibliothequeIcones()
                    .recupereDuProjet(fileProjet.getAbsoluteFile().getParentFile().toPath());
        } catch (IOException ex) {
            Logger.getLogger(EditeurPanovisu.class.getName()).log(Level.WARNING, null, ex);
        }
    }
```

  Dans le traitement de fin d'ouverture, remplacer `getGestionnaireInterface().rafraichit();` (ligne 6275) par :

```java
                getGestionnaireInterface().rafraichitIconesImportees();
                getGestionnaireInterface().rafraichit();
                Platform.runLater(EditeurPanovisu::avertitIconesManquantes);
```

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

  Le chargement d'un modèle (ligne 11913) appelle aussi `avertitIconesManquantes()` après `afficheTemplate()`.

- [ ] **Step 4: icônes de hotspots** — ajouter :

```java
    /** Icône d'un hotspot ; si elle manque, elle est signalée et remplacée par celle par défaut. */
    private static File fichierIcone(TypeIcone type, String nom) {
        BibliothequeIcones icones = GestionnaireInterfaceController.getBibliothequeIcones();
        if (nom != null && !nom.isEmpty() && icones.trouve(type, nom).isEmpty()) {
            GestionnaireInterfaceController.signaleIconeManquante(nom);
        }
        return icones.trouveOuDefaut(type, nom).toFile();
    }
```

  Remplacer les constructions `new File(getStrRepertAppli() + … + "theme" + … + "hotspots" + … + X)` :

| Méthode / variable | Après |
|---|---|
| `reconstruireIconeHotspot`, `fileIcone` | `fichierIcone(typeDe(hotspot), nomFichierIcone)` |
| `fileIconeDefaut` (7648) | `fichierIcone(TypeIcone.PANORAMIQUE, nomIconeAUtiliser)` |
| `fileIconeDefaut` (7806) | `fichierIcone(TypeIcone.PANORAMIQUE, strNomfichierHS)` |
| `fileHotspot` (7927) | `fichierIcone(TypeIcone.PANORAMIQUE, strNomHotspot)` |
| `fileHotspotImage` (8325) | `fichierIcone(TypeIcone.PHOTO, strNomHotspotImage)` |
| `fileHotspotHTML` (8580) | `fichierIcone(TypeIcone.HTML, strNomHotspotHTML)` |

```java
    private static TypeIcone typeDe(Object hotspot) {
        return hotspot instanceof HotspotImage ? TypeIcone.PHOTO
                : hotspot instanceof HotspotHTML ? TypeIcone.HTML : TypeIcone.PANORAMIQUE;
    }
```

  Le répertoire initial du sélecteur (8057-8062) reste `theme/hotspots`.

- [ ] **Step 5: icône choisie pour un seul hotspot** — remplacer `Image imgChoisie = new Image("file:" + fileChoisi.getAbsolutePath());` et `String nomFichierSource = fileChoisi.getName();` par :

```java
                        // Une icône livrée garde son nom ; toute autre est importée pour être retrouvée à la réouverture.
                        BibliothequeIcones icones = GestionnaireInterfaceController.getBibliothequeIcones();
                        java.nio.file.Path choisie = fileChoisi.toPath().toAbsolutePath();
                        String nomFichierSource = icones.trouve(TypeIcone.PANORAMIQUE, fileChoisi.getName())
                                .filter(f -> f.toAbsolutePath().equals(choisie)).isPresent()
                                        ? fileChoisi.getName()
                                        : icones.importe(TypeIcone.PANORAMIQUE, choisie);
                        Image imgChoisie = new Image(
                                icones.trouveOuDefaut(TypeIcone.PANORAMIQUE, nomFichierSource).toUri().toString());
```

  Le `catch (Exception ex)` existant n'écrit que dans la console : y ajouter l'`Alert` d'erreur, texte `interface.importerIconeErreur`.

- [ ] **Step 6: visite générée** — après la copie de `panovisu/images/boussoles` (2292) :

```java
            copieFichierRepertoire(
                    fichierIcone(TypeIcone.BOUSSOLE, getGestionnaireInterface().getStrImageBoussole()).getAbsolutePath(),
                    fileBoussoleRepert.getAbsolutePath());
```

  Pour les GIF, le premier argument des trois `copieFichierRepertoire` (2415, 2426, 2436) devient respectivement `fichierIcone(TypeIcone.PANORAMIQUE, strNomfichierHS).getAbsolutePath()`, `fichierIcone(TypeIcone.PHOTO, strNomfichierHSImage).getAbsolutePath()` et `fichierIcone(TypeIcone.HTML, strNomfichierHSHTML).getAbsolutePath()`.

- [ ] **Step 7: contrôle** — `grep -nE '"/?theme/?(hotspots|photos|html)?"' src/editeurpanovisu/EditeurPanovisu.java` : pour ces trois dossiers, il ne reste que le répertoire initial du sélecteur.

- [ ] **Step 8: aide** — dans `aide/aide.md`, rubrique « Hotspots Panoramique, Photo et HTML », après « Choisissez une **icône**… » :

```markdown
- **Importer...** ajoute votre propre icône, au format PNG ou GIF. Elle reste disponible dans tous vos projets. À l'enregistrement, une copie est placée dans le dossier `icones`, à côté du fichier du projet : gardez les deux ensemble si vous déplacez le projet.
```

  Rubrique « Boussole », après « Choisissez un modèle, … » :

```markdown
**Importer...** ajoute votre propre boussole, au format PNG. Utilisez une image carrée à fond transparent, avec le nord en haut.
```

- [ ] **Step 9: suite complète** — `mvn -B -o test -Dskip.build.increment=true` ; Expected: aucun échec, 62 tests.

- [ ] **Step 10: essai de bout en bout** dans une copie isolée de `target/app-input`, avec `-Duser.home=<dossier temporaire>` :
  1. importer une icône par type et une boussole, dont un GIF et un fichier nommé `Étoile; 1.png` ;
  2. choisir une icône hors de `theme/` pour un seul hotspot ;
  3. enregistrer : `icones/` contient les seules icônes utilisées ;
  4. rouvrir avec un autre `user.home` vide : tout s'affiche, sans avertissement ;
  5. supprimer `icones/`, puis rouvrir avec un `user.home` vide : icônes par défaut et un seul message ;
  6. générer la visite : la boussole importée est dans `panovisu/images/boussoles/` et s'affiche ;
  7. « Enregistrer sous » dans un autre dossier : `icones/` y est aussi ;
  8. ouvrir un projet antérieur sans icône importée : aucun changement, aucun dossier créé.

- [ ] **Step 11: commit** — `feat(projet): les icones importees suivent le projet et la visite (#13)`
