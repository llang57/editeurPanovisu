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

    static String hotspotPDF(Object pdf) {
        return "   [hotspotHTML==>longitude:1.0;latitude:2.0;lienExterieur:true;url:;info:a;nomIconeSource:;fichierPDF:"
                + ReferencesProjet.encode(pdf.toString()) + "]\n";
    }

    @Test
    void lePDFDUnHotspotSuitLeProjet() throws IOException {
        Path pdf = cree("projet/pdf/Mon plan;1 [a].pdf");
        String absolu = hotspotPDF("") + hotspotPDF(pdf);
        String ecrit = ReferencesProjet.ecrit(absolu, racine.resolve("projet"));
        assertEquals(hotspotPDF("") + hotspotPDF("pdf/Mon plan;1 [a].pdf"), ecrit);
        assertEquals(absolu, ReferencesProjet.lit(ecrit, racine.resolve("projet")).texte());
        assertEquals(Set.of(racine.resolve("ailleurs").resolve("pdf").resolve("Mon plan;1 [a].pdf").toString()),
                ReferencesProjet.lit(ecrit, racine.resolve("ailleurs")).introuvables());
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
