package editeurpanovisu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** PDF copiés dans la visite, discussion #15. */
class FichiersPDFTest {

    @TempDir
    Path racine;

    private String pdf(String nom, String contenu) throws IOException {
        Path fichier = racine.resolve(nom);
        Files.createDirectories(fichier.getParent());
        return Files.writeString(fichier, contenu).toString();
    }

    @Test
    void nomSurPourLeServeur() throws IOException {
        FichiersPDF pdfs = new FichiersPDF(racine.resolve("visite/pdf"));
        assertEquals("Depliant-d-ete-1.pdf", pdfs.publie(pdf("a/Dépliant d'été (1).PDF", "x")).orElseThrow());
        assertEquals("document.pdf", pdfs.publie(pdf("a/\u65e5\u672c.pdf", "y")).orElseThrow());
    }

    @Test
    void homonymesDistinctsEtMemeFichierCopieUneFois() throws IOException {
        Path dossier = racine.resolve("visite/pdf");
        FichiersPDF pdfs = new FichiersPDF(dossier);
        String a = pdf("a/Plan.pdf", "un");
        String b = pdf("b/plan.pdf", "deux");
        assertEquals("Plan.pdf", pdfs.publie(a).orElseThrow());
        assertEquals("plan-2.pdf", pdfs.publie(b).orElseThrow());
        assertEquals("Plan.pdf", pdfs.publie(a).orElseThrow());
        assertEquals("un", Files.readString(dossier.resolve("Plan.pdf")));
        assertEquals("deux", Files.readString(dossier.resolve("plan-2.pdf")));
    }

    @Test
    void fichierAbsentSignale() throws IOException {
        FichiersPDF pdfs = new FichiersPDF(racine.resolve("visite/pdf"));
        String absent = racine.resolve("rien.pdf").toString();
        assertTrue(pdfs.publie(absent).isEmpty());
        assertEquals(Set.of(absent), pdfs.absents());
    }
}
