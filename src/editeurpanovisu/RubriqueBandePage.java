package editeurpanovisu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.application.Application;
import javafx.geometry.Pos;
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
        StackPane.setAlignment(tfAdresse, Pos.TOP_LEFT);
        Label lblHauteur = new Label(textes.getString("interface.bandeHauteur"));
        HBox hauteur = new HBox(10, lblHauteur, spHauteur);
        hauteur.setAlignment(Pos.CENTER_LEFT);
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
