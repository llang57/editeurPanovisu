package editeurpanovisu;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.paint.Color;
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

    @Test
    @DisplayName("rubrique PDF : réglages relus, puis valeurs par défaut pour un projet qui n'en a pas")
    void reglagesPDF() {
        GestionnaireInterfaceController gi = new GestionnaireInterfaceController();
        gi.setTemplate(List.of("styleHotspotPDF=pdf5.png", "tailleHotspotsPDF=40", "couleurHotspotsPDF=1565c0"));
        assertEquals("pdf5.png", gi.getStrStyleHotSpotPDF());
        assertEquals(40, gi.getiTailleHotspotsPDF());
        assertEquals(Color.web("#1565c0"), gi.getCouleurHotspotsPDF());

        gi.setTemplate(List.of("styleHotspotHTML=html1.png"));
        assertEquals("pdf1.png", gi.getStrStyleHotSpotPDF());
        assertEquals("pdf1.png", GestionnaireInterfaceController.strNomfichierHSPDF);
        assertEquals(25, gi.getiTailleHotspotsPDF());
        assertEquals(Color.web("#c62828"), gi.getCouleurHotspotsPDF());

        gi.setTemplate(List.of("styleHotspotPDF=../x.png"));
        assertEquals("pdf1.png", gi.getStrStyleHotSpotPDF());
        GestionnaireInterfaceController.videIconesManquantes();
    }

    @Test
    @DisplayName("animation et agrandissement par défaut : relus, puis remis à zéro pour un projet qui n'en a pas")
    void survolEtAnimationParDefaut() {
        GestionnaireInterfaceController gi = new GestionnaireInterfaceController();
        gi.setTemplate(List.of("animationHotspotsPDF=pulse", "agrandissementHotspotsPDF=true",
                "agrandissementHotspotsPano=true", "animationHotspotsPhoto=glow", "agrandissementHotspotsHTML=true"));
        assertEquals("pulse", gi.getStrTypeAnimationPDFDefaut());
        assertEquals(true, gi.isbHotspotsPDFAgrandisDefaut());
        assertEquals(true, gi.isbHotspotsPanoAgrandisDefaut());
        assertEquals("glow", gi.getStrTypeAnimationPhotoDefaut());
        assertEquals(false, gi.isbHotspotsPhotoAgrandisDefaut());
        assertEquals(true, gi.isbHotspotsHTMLAgrandisDefaut());

        gi.setTemplate(List.of("styleHotspotPDF=pdf1.png"));
        assertEquals("none", gi.getStrTypeAnimationPDFDefaut());
        assertEquals(false, gi.isbHotspotsPDFAgrandisDefaut());
        assertEquals(false, gi.isbHotspotsPanoAgrandisDefaut());
        assertEquals("none", gi.getStrTypeAnimationPhotoDefaut());
        assertEquals(false, gi.isbHotspotsHTMLAgrandisDefaut());
    }

    @Test
    @DisplayName("« Appliquer à tous » : les hotspots HTML et PDF ne se mélangent pas")
    void appliqueATousSepare() throws Exception {
        Panoramique pano = new Panoramique();
        HotspotHTML html = new HotspotHTML();
        HotspotHTML pdf = new HotspotHTML();
        pdf.setStrFichierPDF("plan.pdf");
        pano.addHotspotHTML(html);
        pano.addHotspotHTML(pdf);
        FutureTask<Void> surLeFilJavaFX = new FutureTask<>(() -> {
            Panoramique avant = EditeurPanovisu.getPanoramiquesProjet()[0];
            int nombreAvant = EditeurPanovisu.getiNombrePanoramiques();
            try {
                EditeurPanovisu.getPanoramiquesProjet()[0] = pano;
                EditeurPanovisu.setiNombrePanoramiques(1);
                GestionnaireInterfaceController.appliqueATous(true, hs -> hs.setStrNomIconeSource("pdf2.png"));
                GestionnaireInterfaceController.appliqueATous(false, hs -> hs.setStrNomIconeSource("html2.png"));
            } finally {
                EditeurPanovisu.getPanoramiquesProjet()[0] = avant;
                EditeurPanovisu.setiNombrePanoramiques(nombreAvant);
            }
            return null;
        });
        Platform.runLater(surLeFilJavaFX);
        surLeFilJavaFX.get(30, TimeUnit.SECONDS);
        assertEquals("html2.png", html.getStrNomIconeSource());
        assertEquals("pdf2.png", pdf.getStrNomIconeSource());
    }
}
