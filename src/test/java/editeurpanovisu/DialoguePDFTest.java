package editeurpanovisu;

import java.io.File;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@DisplayName("Boîte du hotspot PDF")
class DialoguePDFTest {

    private static boolean toolkitPret;

    @BeforeAll
    static void demarreJavaFX() {
        try {
            CountDownLatch demarre = new CountDownLatch(1);
            Platform.startup(demarre::countDown);
            toolkitPret = demarre.await(15, TimeUnit.SECONDS);
        } catch (IllegalStateException dejaDemarre) {
            toolkitPret = true;
        } catch (Throwable indisponible) {
            toolkitPret = false;
        }
    }

    private static void surLeFilJavaFX(Callable<Void> essai) throws Exception {
        assumeTrue(toolkitPret, "toolkit JavaFX indisponible (environnement sans affichage) — test ignoré");
        FutureTask<Void> tache = new FutureTask<>(essai);
        Platform.runLater(tache);
        tache.get(30, TimeUnit.SECONDS);
    }

    private static boolean peutValider(DialoguePDF dialogue) {
        return !dialogue.boite.getDialogPane().lookupButton(dialogue.valider).isDisable();
    }

    @Test
    @DisplayName("sans texte saisi, le nom du fichier sert d'infobulle")
    void texteParDefaut() {
        assertEquals("Plan du site", DialoguePDF.texteParDefaut("", new File("Plan du site.pdf")));
        assertEquals("Plan", DialoguePDF.texteParDefaut(null, new File("Plan.PDF")));
        assertEquals("Mon texte", DialoguePDF.texteParDefaut("Mon texte", new File("Plan.pdf")));
    }

    @Test
    @DisplayName("on ne valide pas sans fichier, et rien n'est modifié avant la validation")
    void validation() throws Exception {
        surLeFilJavaFX(() -> {
            HotspotHTML hs = new HotspotHTML();
            DialoguePDF dialogue = new DialoguePDF(hs, null);
            assertFalse(peutValider(dialogue));

            dialogue.choisit(new File("Plan du site.pdf").getAbsoluteFile());
            assertTrue(peutValider(dialogue));
            assertEquals("Plan du site", dialogue.tfTexte.getText());
            assertFalse(hs.isPDF());
            assertEquals("", hs.getStrInfo());

            dialogue.enregistre();
            assertTrue(hs.isPDF());
            assertEquals("Plan du site", hs.getStrInfo());
            assertEquals("center", hs.getStrPositionHTML());
            return null;
        });
    }

    @Test
    @DisplayName("changer de fichier renouvelle le texte proposé, pas le texte saisi")
    void changementDeFichier() throws Exception {
        surLeFilJavaFX(() -> {
            HotspotHTML hs = new HotspotHTML();
            hs.setStrFichierPDF(new File("ancien.pdf").getAbsolutePath());
            hs.setStrInfo("ancien");
            DialoguePDF dialogue = new DialoguePDF(hs, null);
            dialogue.choisit(new File("nouveau.pdf"));
            assertEquals("nouveau", dialogue.tfTexte.getText());

            dialogue.tfTexte.setText("Horaires d'été");
            dialogue.choisit(new File("autre.pdf"));
            assertEquals("Horaires d'été", dialogue.tfTexte.getText());
            return null;
        });
    }
}
