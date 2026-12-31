package editeurpanovisu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Sans affichage, les tests sont ignorés. */
@DisplayName("Rubriques En-tête et Pied de page")
class RubriqueBandePageTest {
    private static final ResourceBundle textes =
            ResourceBundle.getBundle("editeurpanovisu.i18n.PanoVisu", Locale.FRENCH);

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

    @BeforeEach
    void exigeToolkit() {
        assumeTrue(toolkitPret, "toolkit JavaFX indisponible (environnement sans affichage) — test ignoré");
    }

    private static void surFilJavaFX(Callable<Void> essai) throws Exception {
        FutureTask<Void> tache = new FutureTask<>(essai);
        Platform.runLater(tache);
        tache.get(30, TimeUnit.SECONDS);
    }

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
}
