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
    void lePDFDUnHotspotEstDansLeZip() throws IOException {
        Path pdf = cree("ailleurs/Mon plan.pdf");
        ArchiveProjet.Contenu contenu = ArchiveProjet.prepare(ReferencesProjetTest.hotspotPDF(pdf));
        assertEquals(Set.of("pdf/Mon plan.pdf"), contenu.fichiers().keySet());
        Path zip = racine.resolve("visite.zip");
        ArchiveProjet.exporte(contenu, "visite.pvu", racine, zip);
        Path pvu = ArchiveProjet.importe(zip, Files.createDirectory(racine.resolve("import")));
        assertEquals(ReferencesProjetTest.hotspotPDF("pdf/Mon plan.pdf"), Files.readString(pvu));
        assertEquals("ailleurs/Mon plan.pdf", Files.readString(pvu.resolveSibling("pdf").resolve("Mon plan.pdf")));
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
