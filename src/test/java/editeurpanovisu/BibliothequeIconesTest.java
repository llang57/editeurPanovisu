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
