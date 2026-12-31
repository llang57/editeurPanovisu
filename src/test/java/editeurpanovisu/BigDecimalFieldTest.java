package editeurpanovisu;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * En français, le format écrit « 12,5 » : le champ refusait la virgule, restait vide, et passait à 0
 * dès que l'utilisateur en sortait.
 */
@DisplayName("Champ numérique — affichage et saisie")
class BigDecimalFieldTest {

    private static boolean toolkitPret;
    private Locale langueInitiale;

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
    void enFrancais() {
        assumeTrue(toolkitPret, "toolkit JavaFX indisponible (environnement sans affichage) — test ignoré");
        langueInitiale = Locale.getDefault();
        Locale.setDefault(Locale.FRANCE);
    }

    @AfterEach
    void langueDOrigine() {
        if (langueInitiale != null) {
            Locale.setDefault(langueInitiale);
        }
    }

    private static BigDecimalField champ(String strValeur) throws InterruptedException {
        BigDecimalField champ = new BigDecimalField(new BigDecimal(strValeur));
        attendJavaFX();
        return champ;
    }

    /** L'affichage est différé par {@code Platform.runLater}. */
    private static void attendJavaFX() throws InterruptedException {
        CountDownLatch fait = new CountDownLatch(1);
        Platform.runLater(fait::countDown);
        assertTrue(fait.await(10, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("la valeur est affichée, avec une virgule et sans zéros inutiles")
    void affichage() throws InterruptedException {
        assertEquals("20", champ("20").getText());
        assertEquals("-12,5", champ("-12.5").getText());
    }

    @Test
    @DisplayName("traverser le champ sans rien saisir ne change pas la valeur, même non arrondie")
    void traverseSansSaisie() throws InterruptedException {
        BigDecimalField champ = champ("12.3456");
        champ.validateAndFormat();
        assertEquals(new BigDecimal("12.3456"), champ.getNumber());
    }

    @Test
    @DisplayName("la virgule et le point sont acceptés")
    void virguleEtPoint() throws InterruptedException {
        BigDecimalField champ = champ("20");
        champ.setText("7,5");
        champ.validateAndFormat();
        assertEquals(new BigDecimal("7.5"), champ.getNumber());
        champ.setText("8.25");
        champ.validateAndFormat();
        assertEquals(new BigDecimal("8.25"), champ.getNumber());
        assertEquals("8,25", champ.getText());
    }

    @Test
    @DisplayName("une saisie vide ou incomplète rend la valeur précédente")
    void saisieAbandonnee() throws InterruptedException {
        BigDecimalField champ = champ("20");
        for (String strSaisie : new String[]{"", "-", ","}) {
            champ.setText(strSaisie);
            champ.validateAndFormat();
            assertEquals(new BigDecimal("20"), champ.getNumber());
            assertEquals("20", champ.getText());
        }
    }

    @Test
    @DisplayName("les lettres sont refusées et les limites appliquées")
    void lettresEtLimites() throws InterruptedException {
        BigDecimalField champ = champ("20");
        champ.setMinValue(BigDecimal.ZERO);
        champ.setMaxValue(new BigDecimal(2000));
        champ.setText("20a");
        assertEquals("20", champ.getText());
        champ.setText("5000");
        champ.validateAndFormat();
        assertEquals(new BigDecimal(2000), champ.getNumber());
        champ.setText("-3");
        champ.validateAndFormat();
        assertEquals(BigDecimal.ZERO, champ.getNumber());
    }
}
