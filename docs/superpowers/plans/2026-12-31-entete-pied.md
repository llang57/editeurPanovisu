# En-tête et pied de page — plan d'implémentation

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** deux bandes au-dessus et au-dessous du panorama, réglées dans *Modèle d'Interface* (code HTML ou page web).

**Architecture:** `BandePage` (record, sans JavaFX) porte les réglages, leur écriture sur une ligne, la page publiée et l'insertion dans `index.html`. `RubriqueBandePage` est le panneau de réglage, utilisé deux fois. `GestionnaireInterfaceController` garde les deux bandes avec le reste du modèle. Dans la visite, chaque bande est un `iframe` ; le panorama prend la hauteur restante.

**Tech Stack:** Java 25 (`--enable-preview`), JavaFX 19, JUnit 5, jQuery (`panovisu.js`).

**Spec:** `docs/superpowers/specs/2026-12-31-entete-pied-design.md`

## Global Constraints

- Hauteur de 20 à 400 px ; 80 pour l'en-tête, 50 pour le pied ; « Afficher sur téléphone » décoché.
- Sans bande publiée, `index.html` est identique au caractère près.
- Clés `bandeEntete` et `bandePied` ; textes en Base64 URL sans `=`. Pas de `;` : la lecture du projet coupe le bloc `Interface` à cet endroit.
- Sources en UTF-8 et CRLF ; `PanoVisu_fr.properties` en ASCII `\uXXXX` ; `PanoVisu.properties` a un BOM et ne doit pas emporter son numéro de build.
- `mvn -B -o … -Dskip.build.increment=true`. Ne pas commiter `build.num`, `derniersprojets.cfg`, `clean_emojis.py`.
- Branche `feat/entete-pied`, créée depuis `fix/ouverture-projet` (ou `master` après sa fusion) : le plein écran en dépend. Numéros de ligne : commit `71f7f5ee`. `EP` = `EditeurPanovisu.java`, `GI` = `GestionnaireInterfaceController.java`.

## Review Focus

- `setTemplate` lit une valeur avec `split("=")[1]` et prend toute ligne contenant `image=` pour un logo (`GI:6793`) : d'où le Base64.
- `strFichierHTML.replace("PANO", …)` (`EP`, fin de `genereVisite`) modifierait une adresse contenant « PANO » : insérer les bandes après.
- `setTemplate` s'exécute hors du fil JavaFX à l'ouverture d'un projet : n'y toucher aucun contrôle ; `afficheTemplate` remplit les rubriques.
- Remplir une rubrique ne doit pas marquer le projet comme modifié.
- `strGetTemplate()` : ajouter les lignes dans une instruction séparée (débordement de pile de `javac` sur Linux).
- `"$(window).height()-17"` figure quatre fois dans `index.html` ; toutes doivent changer.

---

### Task 1: Réglages, enregistrement et visite générée

**Files:**
- Create: `src/editeurpanovisu/BandePage.java`
- Modify: `GI:473` (champs), `GI:6475` (`strGetTemplate`), `GI:6709` (`setTemplate`, remise à zéro et `case`), accesseurs près de `GI:14120`
- Modify: `EP:2130` (nettoyage), `EP:3526` (après `replace("PANO", …)`), `EP:5442` (nouveau projet, à côté de `setiNombreImagesFond(0)`)
- Test: `src/test/java/editeurpanovisu/BandePageTest.java`, `BandesModeleInterfaceTest.java`

**Interfaces:**
- Produces: `record BandePage(boolean active, int hauteur, boolean page, String html, String adresse, boolean telephone)` ; `BandePage.ENTETE`, `BandePage.PIED` ; `String ecrit()`, `static BandePage lit(String, BandePage defaut)`, `Optional<String> adresseWeb()`, `boolean publiee()`, `String pageHTML()`, `static void publie(Path dossierVisite, BandePage entete, BandePage pied) throws IOException`, `static String insere(String index, BandePage entete, BandePage pied)`, `String cadre(String id, String fichier)` ; `GI.getBandeEntete()/setBandeEntete(BandePage)`, `GI.getBandePied()/setBandePied(BandePage)`.

- [ ] **Step 1 : tests qui échouent**

`BandePageTest.java` :

```java
package editeurpanovisu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("En-tête et pied de page de la visite")
class BandePageTest {
    private static final String INDEX = """
            <body>
                    <header>

                    </header>
                    <article style="height : 800px;">
                    </article>
                    <script>
                        $(function() {
                            $(window).resize(function(){
                                $("article").height($(window).height()-17);
                                $("#pano").height($(window).height()-17);
                            })
                            $("article").height($(window).height()-17);
                            $("#pano").height($(window).height()-17);
                        });
                    </script>
            </body>
            """;

    @TempDir Path tmp;

    private static BandePage html(String code) {
        return new BandePage(true, 90, false, code, "", false);
    }

    private static BandePage web(String adresse) {
        return new BandePage(true, 60, true, "", adresse, true);
    }

    @Test
    void relectureDesCaracteresGenants() {
        var bande = new BandePage(true, 120, false,
                "<a href=\"x?a=1;b=2\">[é]</a>\r\n<!-- image=1 # PANO -->", "https://exemple.fr/?q=[1]", true);
        String ligne = bande.ecrit();
        assertTrue(ligne.matches("[\\w,-]*"), ligne);
        assertEquals(bande, BandePage.lit(ligne, BandePage.ENTETE));
    }

    @Test
    void ligneAbimeeOuVideDonneLeDefaut() {
        for (String ligne : new String[]{"", "true", "true,x,false,true,,", "true,80,false,true,*,"}) {
            assertEquals(BandePage.PIED, BandePage.lit(ligne, BandePage.PIED), ligne);
        }
        assertEquals(400, BandePage.lit("true,9999,false,true,,", BandePage.PIED).hauteur());
    }

    @Test
    void adresses() {
        assertEquals(Optional.of("https://www.exemple.fr/a"), web(" www.exemple.fr/a ").adresseWeb());
        assertEquals(Optional.of("http://exemple.fr"), web("http://exemple.fr").adresseWeb());
        assertEquals(Optional.of("https://exemple.fr:8080/a"), web("exemple.fr:8080/a").adresseWeb());
        for (String refusee : new String[]{"", "javascript:alert(1)", "file:///c:/x", "a b.fr"}) {
            assertEquals(Optional.empty(), web(refusee).adresseWeb(), refusee);
            assertFalse(web(refusee).publiee(), refusee);
        }
        assertFalse(html("  ").publiee());
        assertFalse(BandePage.ENTETE.publiee());
    }

    @Test
    void fragmentEtPageComplete() {
        String page = html("<b>Été</b>").pageHTML();
        assertTrue(page.contains("charset=\"utf-8\"") && page.contains("<base target=\"_blank\">")
                && page.contains("<b>Été</b>"), page);
        assertEquals("<!DOCTYPE html><html><head lang=\"fr\"><base target=\"_blank\"><title>x</title></head></html>",
                html("<!DOCTYPE html><html><head lang=\"fr\"><title>x</title></head></html>").pageHTML());
        String avecBase = "<html><head><base href=\"https://a.fr/\"></head></html>";
        assertEquals(avecBase, html(avecBase).pageHTML());
    }

    @Test
    void sansBandeIndexIdentique() {
        assertEquals(INDEX, BandePage.insere(INDEX, BandePage.ENTETE, BandePage.PIED));
        assertEquals(INDEX, BandePage.insere(INDEX, html(""), web("file:///x")));
    }

    @Test
    void bandesDansIndex() {
        String index = BandePage.insere(INDEX, html("<b>x</b>"), web("https://a.fr/?a=1&b=\"PANO$1\""));
        assertFalse(index.contains("$(window).height()-17"), index);
        assertEquals(4, index.split("height\\(hauteurPano\\(\\)\\)", -1).length - 1);
        assertTrue(index.contains("src=\"bandes/entete.html\"") && index.contains("height:90px"), index);
        assertTrue(index.contains("src=\"https://a.fr/?a=1&amp;b=&quot;PANO$1&quot;\""), index);
        assertTrue(index.indexOf("bandeEntete\"") < index.indexOf("<article")
                && index.indexOf("</article>") < index.indexOf("bandePied\""), index);
        assertTrue(index.contains("class=\"bandePage masqueTelephone\" id=\"bandeEntete\""), index);
        assertTrue(index.contains("class=\"bandePage\" id=\"bandePied\""), index);
    }

    @Test
    void publieEtNettoie() throws IOException {
        BandePage.publie(tmp, html("<b>x</b>"), web("a.fr"));
        assertTrue(Files.readString(tmp.resolve("bandes/entete.html")).contains("<b>x</b>"));
        assertFalse(Files.exists(tmp.resolve("bandes/pied.html")));
        BandePage.publie(tmp, BandePage.ENTETE, html("y"));
        assertFalse(Files.exists(tmp.resolve("bandes/entete.html")));
        assertTrue(Files.exists(tmp.resolve("bandes/pied.html")));
    }
}
```

`BandesModeleInterfaceTest.java` reprend le démarrage du toolkit de `ModeSourisModeleInterfaceTest` (`demarreJavaFX`, `exigeToolkit`, à recopier) et contient :

```java
    @Test
    void allerRetour() {
        var bande = new BandePage(true, 100, false, "<img src=\"a=b\">\n[x];", "a.fr", true);
        var source = new GestionnaireInterfaceController();
        source.setBandeEntete(bande);
        source.setBandePied(new BandePage(true, 40, true, "", "b.fr", false));
        String modele = source.strGetTemplate();
        var cible = new GestionnaireInterfaceController();
        cible.setTemplate(Arrays.asList(modele.split("\n")));
        assertEquals(bande, cible.getBandeEntete());
        assertEquals("b.fr", cible.getBandePied().adresse());
    }

    @Test
    void ancienProjetSansBande() {
        var gi = new GestionnaireInterfaceController();
        gi.setBandeEntete(new BandePage(true, 100, false, "x", "", true));
        gi.setTemplate(List.of("souris=oui"));
        assertEquals(BandePage.ENTETE, gi.getBandeEntete());
        assertEquals(BandePage.PIED, gi.getBandePied());
    }
```

- [ ] **Step 2 : vérifier l'échec**

Run: `mvn -B -o -q test -Dskip.build.increment=true -Dtest='BandePageTest,BandesModeleInterfaceTest'`
Expected: échec de compilation, `cannot find symbol: BandePage`.

- [ ] **Step 3 : `BandePage.java`**

```java
package editeurpanovisu;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bande affichée au-dessus ou au-dessous du panorama : code HTML ou page web, dans un cadre isolé.
 *
 * @param page      {@code true} pour une page web, {@code false} pour le code HTML
 * @param telephone affichée aussi sur téléphone
 */
record BandePage(boolean active, int hauteur, boolean page, String html, String adresse, boolean telephone) {

    static final int HAUTEUR_MIN = 20;
    static final int HAUTEUR_MAX = 400;
    static final BandePage ENTETE = new BandePage(false, 80, false, "", "", false);
    static final BandePage PIED = new BandePage(false, 50, false, "", "", false);

    private static final Pattern PAGE_COMPLETE = Pattern.compile("(?is)<html[\\s>]");
    private static final Pattern HEAD = Pattern.compile("(?i)<head(\\s[^>]*)?>");
    private static final Pattern BASE = Pattern.compile("(?i)<base[\\s>]");
    private static final Pattern SCHEMA = Pattern.compile("(?i)^https?://.*");

    private static final String HAUTEUR_ACTUELLE = "$(window).height()-17";
    private static final String HEADER = "        <header>\n\n        </header>\n";
    private static final String FIN_ARTICLE = "        </article>\n";
    private static final String DEBUT_SCRIPT = "            $(function() {\n";

    BandePage {
        hauteur = Math.clamp(hauteur, HAUTEUR_MIN, HAUTEUR_MAX);
    }

    /** Une ligne sans « = », « ; » ni crochet : la lecture du projet les interpréterait. */
    String ecrit() {
        return active + "," + hauteur + "," + page + "," + telephone + "," + code(html) + "," + code(adresse);
    }

    static BandePage lit(String ligne, BandePage defaut) {
        String[] v = ligne.split(",", -1);
        if (v.length != 6) {
            return defaut;
        }
        try {
            return new BandePage(Boolean.parseBoolean(v[0]), Integer.parseInt(v[1]), Boolean.parseBoolean(v[2]),
                    decode(v[4]), decode(v[5]), Boolean.parseBoolean(v[3]));
        } catch (IllegalArgumentException e) {
            return defaut;
        }
    }

    private static String code(String texte) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(texte.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String texte) {
        return new String(Base64.getUrlDecoder().decode(texte), StandardCharsets.UTF_8);
    }

    /** Adresse complète, ou vide si elle n'est pas utilisable dans une visite. */
    Optional<String> adresseWeb() {
        String a = adresse.strip();
        if (a.isEmpty() || a.chars().anyMatch(Character::isWhitespace)) {
            return Optional.empty();
        }
        if (SCHEMA.matcher(a).matches()) {
            return Optional.of(a);
        }
        // « exemple.fr:8080 » n'a pas de schéma, « javascript:… » en a un
        if (a.contains("://") || a.matches("(?i)^[a-z][a-z0-9+-]*:.*")) {
            return Optional.empty();
        }
        return Optional.of("https://" + a);
    }

    boolean publiee() {
        return active && (page ? adresseWeb().isPresent() : !html.isBlank());
    }

    String pageHTML() {
        if (!PAGE_COMPLETE.matcher(html).find()) {
            return "<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n<base target=\"_blank\">\n"
                    + "<style>body{margin:0;font-family:Verdana,Arial,sans-serif}</style>\n</head>\n<body>\n"
                    + html + "\n</body>\n</html>\n";
        }
        Matcher head = HEAD.matcher(html);
        return BASE.matcher(html).find() || !head.find() ? html
                : html.substring(0, head.end()) + "<base target=\"_blank\">" + html.substring(head.end());
    }

    static void publie(Path dossierVisite, BandePage entete, BandePage pied) throws IOException {
        ecritPage(dossierVisite.resolve("bandes/entete.html"), entete);
        ecritPage(dossierVisite.resolve("bandes/pied.html"), pied);
    }

    private static void ecritPage(Path fichier, BandePage bande) throws IOException {
        if (bande.publiee() && !bande.page) {
            Files.createDirectories(fichier.getParent());
            Files.writeString(fichier, bande.pageHTML());
        } else {
            Files.deleteIfExists(fichier);
        }
    }

    /** Ajoute les bandes à la page de la visite ; sans bande publiée, la page est rendue telle quelle. */
    static String insere(String index, BandePage entete, BandePage pied) {
        if (!entete.publiee() && !pied.publiee()) {
            return index;
        }
        return index
                .replace(HEADER, STYLE + entete.cadre("bandeEntete", "bandes/entete.html"))
                .replace(FIN_ARTICLE, FIN_ARTICLE + pied.cadre("bandePied", "bandes/pied.html"))
                .replace(DEBUT_SCRIPT, FONCTION + DEBUT_SCRIPT)
                .replace(HAUTEUR_ACTUELLE, "hauteurPano()");
    }

    /** Cadre de la bande, vide si elle n'est pas publiée. */
    String cadre(String id, String fichier) {
        if (!publiee()) {
            return "";
        }
        String source = page ? adresseWeb().orElseThrow() : fichier;
        return "        <iframe class=\"bandePage" + (telephone ? "" : " masqueTelephone") + "\" id=\"" + id
                + "\" src=\"" + source.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")
                + "\" style=\"width:100%; border:0; background:#fff; height:" + hauteur + "px\"></iframe>\n";
    }

    private static final String STYLE = """
                    <style>
                        .bandePage { display: block; }
                        @media (max-width: 767px), (max-height: 500px) and (pointer: coarse) {
                            .bandePage.masqueTelephone { display: none; }
                        }
                    </style>
            """;

    private static final String FONCTION = """
                        function hauteurPano() {
                            var hauteur = $(window).height() - 17;
                            $(".bandePage:visible").each(function () { hauteur -= $(this).outerHeight(); });
                            return Math.max(hauteur, 100);
                        }
            """;
}
```

L'essai `exemple.fr:8080/a` demande que le motif de schéma exclue le point, ce qui est le cas ; `localhost:8080` est refusé, il faut écrire `http://localhost:8080`.

L'indentation des constantes `HEADER`, `FIN_ARTICLE`, `DEBUT_SCRIPT` est celle de `EP:3471-3483` ; dans `BandePageTest`, `INDEX` doit donc avoir 8 espaces devant `<header>` et 12 devant `$(function`.

- [ ] **Step 4 : brancher le modèle et la génération**

`GI`, après le champ `modeSourisDemarrage` :

```java
    /** Bandes au-dessus et au-dessous du panorama. */
    private BandePage bandeEntete = BandePage.ENTETE;
    private BandePage bandePied = BandePage.PIED;
```

avec leurs quatre accesseurs. `strGetTemplate()`, juste avant `sb.append("calquePartage=")` :

```java
        sb.append("bandeEntete=").append(bandeEntete.ecrit()).append("\n");
        sb.append("bandePied=").append(bandePied.ecrit()).append("\n");
```

`setTemplate()`, avec les autres remises à zéro, puis dans le `switch` :

```java
        bandeEntete = BandePage.ENTETE;
        bandePied = BandePage.PIED;
```
```java
                    case "bandeEntete":
                        bandeEntete = BandePage.lit(strValeur, BandePage.ENTETE);
                        break;
                    case "bandePied":
                        bandePied = BandePage.lit(strValeur, BandePage.PIED);
                        break;
```

`EP`, après `strFichierHTML.replace("PANO", "panovisu" + i)` :

```java
            BandePage bandeEntete = getGestionnaireInterface().getBandeEntete();
            BandePage bandePied = getGestionnaireInterface().getBandePied();
            BandePage.publie(Path.of(getStrRepertTemp()), bandeEntete, bandePied);
            strFichierHTML = BandePage.insere(strFichierHTML, bandeEntete, bandePied);
```

`EP`, nouveau projet, à côté de `setiNombreImagesFond(0)` :

```java
            getGestionnaireInterface().setBandeEntete(BandePage.ENTETE);
            getGestionnaireInterface().setBandePied(BandePage.PIED);
```

- [ ] **Step 5 : vérifier** — même commande qu'à l'étape 2 : tout passe. Puis `MAVEN_OPTS=-Xss600k mvn -B -o compile -Dskip.build.increment=true` : `BUILD SUCCESS`.

- [ ] **Step 6 : commit** — `feat(visite): en-tete et pied de page dans la visite generee (#14)`

---

### Task 2: Les deux rubriques de *Modèle d'Interface*

**Files:**
- Create: `src/editeurpanovisu/RubriqueBandePage.java`
- Modify: `GI:9121` (création, après « Description »), `GI:11643` (ajout dans `vbOutils` après `apDESC`), `GI:7600` (`afficheTemplate`), les six `PanoVisu*.properties`, `EP` nouveau projet
- Test: `src/test/java/editeurpanovisu/RubriqueBandePageTest.java`

**Interfaces:**
- Consumes: `BandePage` (Task 1), `PaneOutil(String, AnchorPane, double)`, `PaneOutil.setbValide(boolean)`.
- Produces: `RubriqueBandePage(String titre, double largeur, ResourceBundle textes, BandePage valeur, Consumer<BandePage> modifiee)`, `AnchorPane getPanneau()`, `void affiche(BandePage)`, `static Path pageTest(BandePage) throws IOException`.

- [ ] **Step 1 : textes.** Clés à ajouter après `interface.styleInfoBulle` (anglais dans le fichier par défaut et `_en`) :

| Clé | en | fr | de | es | pt |
|---|---|---|---|---|---|
| `interface.bandeEntete` | Header | En-tête | Kopfzeile | Encabezado | Cabeçalho |
| `interface.bandePied` | Footer | Pied de page | Fußzeile | Pie de página | Rodapé |
| `interface.bandeAfficher` | Show | Afficher | Anzeigen | Mostrar | Mostrar |
| `interface.bandeHauteur` | Height (pixels) | Hauteur (pixels) | Höhe (Pixel) | Altura (píxeles) | Altura (píxeis) |
| `interface.bandeCode` | HTML code | Code HTML | HTML-Code | Código HTML | Código HTML |
| `interface.bandePage` | Web page | Page web | Webseite | Página web | Página web |
| `interface.bandeTelephone` | Show on phones | Afficher sur téléphone | Auf Smartphones anzeigen | Mostrar en teléfonos | Mostrar em telemóveis |
| `interface.bandeTester` | Test | Tester | Testen | Probar | Testar |

- [ ] **Step 2 : test qui échoue** (même démarrage du toolkit que `ModeSourisModeleInterfaceTest` ; corps exécuté sur le fil JavaFX par une `FutureTask`)

```java
    @Test
    void remplirNeSignalePasDeModification() throws Exception {
        surFilJavaFX(() -> {
            var recues = new ArrayList<BandePage>();
            var r = new RubriqueBandePage("En-tête", 300, textes, BandePage.ENTETE, recues::add);
            var bande = new BandePage(true, 100, true, "<b>x</b>", "a.fr", true);
            r.affiche(bande);
            assertEquals(List.of(), recues);
            r.cbTelephone.fire();
            assertEquals(new BandePage(true, 100, true, "<b>x</b>", "a.fr", false), recues.getLast());
            r.rbCode.fire();
            assertEquals("a.fr", recues.getLast().adresse());
            assertTrue(r.taHTML.isVisible() && !r.tfAdresse.isVisible());
            return null;
        });
    }

    @Test
    void testerDesactiveSansContenu() throws Exception {
        surFilJavaFX(() -> {
            var r = new RubriqueBandePage("En-tête", 300, textes, BandePage.ENTETE, b -> { });
            assertTrue(r.btnTester.isDisabled());
            r.affiche(new BandePage(true, 80, true, "", "file:///x", false));
            assertTrue(r.btnTester.isDisabled());
            r.tfAdresse.setText("a.fr");
            assertFalse(r.btnTester.isDisabled());
            return null;
        });
    }

    @Test
    void pageDeTestDansUnCadre() throws Exception {
        Path page = RubriqueBandePage.pageTest(new BandePage(true, 80, false, "<b>x</b>", "", false));
        assertTrue(Files.readString(page).contains("src=\"bandes/entete.html\""));
        assertTrue(Files.exists(page.resolveSibling("bandes/entete.html")));
    }
```

Run: `mvn -B -o -q test -Dskip.build.increment=true -Dtest=RubriqueBandePageTest` — Expected: échec de compilation.

- [ ] **Step 3 : `RubriqueBandePage.java`**

```java
package editeurpanovisu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.application.Application;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Rubrique « En-tête » ou « Pied de page » de l'onglet Modèle d'Interface. */
class RubriqueBandePage {
    final CheckBox cbAfficher;
    final Spinner<Integer> spHauteur = new Spinner<>(BandePage.HAUTEUR_MIN, BandePage.HAUTEUR_MAX, 80, 5);
    final RadioButton rbCode;
    final RadioButton rbPage;
    final TextArea taHTML = new TextArea();
    final TextField tfAdresse = new TextField();
    final CheckBox cbTelephone;
    final Button btnTester;

    private final PaneOutil rubrique;
    private final Consumer<BandePage> modifiee;
    /** Vrai pendant que la rubrique est remplie depuis le projet : rien n'est à signaler. */
    private boolean remplissage;

    RubriqueBandePage(String titre, double largeur, ResourceBundle textes, BandePage valeur,
            Consumer<BandePage> modifiee) {
        this.modifiee = modifiee;
        cbAfficher = new CheckBox(textes.getString("interface.bandeAfficher"));
        rbCode = new RadioButton(textes.getString("interface.bandeCode"));
        rbPage = new RadioButton(textes.getString("interface.bandePage"));
        cbTelephone = new CheckBox(textes.getString("interface.bandeTelephone"));
        btnTester = new Button(textes.getString("interface.bandeTester"));
        ToggleGroup choix = new ToggleGroup();
        rbCode.setToggleGroup(choix);
        rbPage.setToggleGroup(choix);
        spHauteur.setEditable(true);
        spHauteur.setPrefWidth(90);
        taHTML.setPrefSize(largeur - 30, 130);
        tfAdresse.setPromptText("https://");
        taHTML.visibleProperty().bind(rbCode.selectedProperty());
        tfAdresse.visibleProperty().bind(rbPage.selectedProperty());

        StackPane saisie = new StackPane(taHTML, tfAdresse);
        StackPane.setAlignment(tfAdresse, javafx.geometry.Pos.TOP_LEFT);
        Label lblHauteur = new Label(textes.getString("interface.bandeHauteur"));
        HBox hauteur = new HBox(10, lblHauteur, spHauteur);
        hauteur.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox reglages = new VBox(10, hauteur, new HBox(15, rbCode, rbPage), saisie, cbTelephone, btnTester);
        reglages.disableProperty().bind(cbAfficher.selectedProperty().not());
        VBox tout = new VBox(12, cbAfficher, reglages);
        tout.setLayoutX(10);
        tout.setLayoutY(10);
        AnchorPane contenu = new AnchorPane(tout);
        contenu.setPrefHeight(330);
        rubrique = new PaneOutil(titre, contenu, largeur);

        affiche(valeur);
        cbAfficher.selectedProperty().addListener((o, a, n) -> signale());
        spHauteur.valueProperty().addListener((o, a, n) -> signale());
        rbPage.selectedProperty().addListener((o, a, n) -> signale());
        taHTML.textProperty().addListener((o, a, n) -> signale());
        tfAdresse.textProperty().addListener((o, a, n) -> signale());
        cbTelephone.selectedProperty().addListener((o, a, n) -> signale());
        // Une hauteur tapée au clavier n'est prise en compte qu'à la validation : la valider en quittant le champ
        spHauteur.focusedProperty().addListener((o, a, n) -> {
            if (!n) {
                spHauteur.increment(0);
            }
        });
        btnTester.setOnAction(e -> teste());
    }

    AnchorPane getPanneau() {
        return new AnchorPane(rubrique.getApPaneOutil());
    }

    void affiche(BandePage b) {
        remplissage = true;
        try {
            cbAfficher.setSelected(b.active());
            spHauteur.getValueFactory().setValue(b.hauteur());
            (b.page() ? rbPage : rbCode).setSelected(true);
            taHTML.setText(b.html());
            tfAdresse.setText(b.adresse());
            cbTelephone.setSelected(b.telephone());
        } finally {
            remplissage = false;
        }
        actualise(valeur());
    }

    private BandePage valeur() {
        Integer h = spHauteur.getValue();
        return new BandePage(cbAfficher.isSelected(), h == null ? BandePage.HAUTEUR_MIN : h, rbPage.isSelected(),
                taHTML.getText(), tfAdresse.getText(), cbTelephone.isSelected());
    }

    private void signale() {
        if (!remplissage) {
            BandePage b = valeur();
            actualise(b);
            modifiee.accept(b);
        }
    }

    private void actualise(BandePage b) {
        rubrique.setbValide(b.active());
        btnTester.setDisable(!b.publiee());
    }

    /** Page qui montre la bande dans un cadre, comme la visite. */
    static Path pageTest(BandePage b) throws IOException {
        Path dossier = Files.createTempDirectory("panovisu-bande");
        BandePage.publie(dossier, b, BandePage.PIED);
        return Files.writeString(dossier.resolve("test.html"),
                "<!DOCTYPE html>\n<html>\n<head><meta charset=\"utf-8\"></head>\n"
                + "<body style=\"background-color:#777; margin:8px\">\n"
                + b.cadre("bandeEntete", "bandes/entete.html") + "</body>\n</html>\n");
    }

    private void teste() {
        try {
            Application app = new Application() {
                @Override
                public void start(Stage stage) {
                }
            };
            app.getHostServices().showDocument(pageTest(valeur()).toUri().toString());
        } catch (IOException ex) {
            Logger.getLogger(RubriqueBandePage.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
}
```

`GI`, après `apDescription.getChildren().addAll(cbAfficheDescription)` :

```java
        rubriqueEntete = new RubriqueBandePage(rbLocalisation.getString("interface.bandeEntete"), largeur,
                rbLocalisation, bandeEntete, b -> { bandeEntete = b; signaleModification(); });
        rubriquePied = new RubriqueBandePage(rbLocalisation.getString("interface.bandePied"), largeur,
                rbLocalisation, bandePied, b -> { bandePied = b; signaleModification(); });
```

avec deux champs `private RubriqueBandePage rubriqueEntete, rubriquePied;` et :

```java
    private static void signaleModification() {
        if (getiNombrePanoramiques() != 0) {
            setbDejaSauve(false);
            getStPrincipal().setTitle(getStPrincipal().getTitle().replace(" *", "") + " *");
        }
    }
```

Dans `vbOutils.getChildren().addAll(…)`, après `apDESC` : `rubriqueEntete.getPanneau(), rubriquePied.getPanneau(),`. Méthode `afficheBandes()`, appelée dans `afficheTemplate()` et par le nouveau projet (`EP`) après les deux `setBande…` :

```java
    void afficheBandes() {
        if (rubriqueEntete != null) {
            rubriqueEntete.affiche(bandeEntete);
            rubriquePied.affiche(bandePied);
        }
    }
```

- [ ] **Step 4 : vérifier** — `RubriqueBandePageTest` passe ; puis la suite entière : `mvn -B -o test -Dskip.build.increment=true`, 0 échec.

- [ ] **Step 5 : commit** — `feat(interface): rubriques En-tete et Pied de page (#14)`

---

### Task 3: Infobulle, aide et vérification complète

**Files:**
- Modify: `panovisu/panovisu.js:53-69`, `aide/aide.md` (après « Description »), `CLAUDE.md`
- Create: `aide/images/entetePied.jpg`

- [ ] **Step 1 : infobulle.** Les positions de la souris sont celles de la page, l'infobulle est placée dans la visite :

```js
    afficheInfobulle = function (evenement) {
        var origine = $("#" + idInfoBulle).offsetParent().offset() || { top: 0, left: 0 };
        var pageY = evenement.pageY - origine.top;
        var haut = pageY + decalageY;
        var gauche = evenement.pageX - origine.left + decalageX;
```

et, plus bas, `haut = pageY - decalageY - …`. `offsetParent()` d'un élément masqué rend `<html>` : vérifier que l'infobulle est affichée au moment du calcul, sinon la montrer d'abord.

- [ ] **Step 2 : visite de contrôle.** Générer depuis l'application une visite avec deux bandes (en-tête en code avec un lien et un champ de saisie, pied en page web servie localement), la servir et vérifier avec Playwright :

| Cas | Attendu |
|---|---|
| 1280 × 720 | en-tête, panorama et pied jointifs, sans défilement ; barre, boussole et vignettes dans le panorama |
| 820 × 1180, tactile | bandes visibles |
| 390 × 780 et 780 × 390, tactile | bandes absentes, panorama de même taille que sans bande ; présentes si la case est cochée |
| Plein écran, puis sortie | panorama sur tout l'écran, puis taille d'origine |
| Redimensionnement 1280 → 600 → 1280 | bandes masquées puis revenues, panorama ajusté |
| Survol d'un hotspot en haut et en bas | infobulle près du pointeur, avec et sans bande, et en plein écran |
| Texte tapé dans l'en-tête | reçu par le champ ; le lien ouvre un nouvel onglet |

- [ ] **Step 3 : sans bande.** Générer la même visite avec le code d'avant et celui d'après, sans bande : `index.html` identique, seul `panovisu.js` diffère.

- [ ] **Step 4 : parcours dans l'application.** Saisir, enregistrer, ouvrir un autre projet (rubriques vides), rouvrir (valeurs revenues, sans astérisque), enregistrer puis charger un modèle, nouveau projet (rubriques vides).

- [ ] **Step 5 : aide.** Section « En-tête et pied de page » : réglages, « Tester », liens, images à citer par leur adresse complète, sites qui refusent les cadres, adresse en `https://` pour une visite publiée en `https://`, plein écran et téléphone. Capture de la rubrique ouverte, thème `MINIMALISTE_BLEU_CLAIR`. Mettre à jour la ligne #14 de `CLAUDE.md`.

- [ ] **Step 6 : suite complète, puis commit** — `feat(visite): infobulle placee sous l'en-tete, aide de l'en-tete et du pied de page (#14)`. Lancer ensuite l'application pour que le mainteneur teste avant toute fusion.
