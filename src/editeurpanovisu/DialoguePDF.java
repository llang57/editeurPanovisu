package editeurpanovisu;

import java.io.File;
import java.util.Locale;
import java.util.ResourceBundle;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** Boîte de saisie d'un hotspot PDF. Le hotspot n'est modifié qu'à la validation. */
final class DialoguePDF {

    private static final double LARGEUR_MIN = 400;
    private static final double LARGEUR_MAX = 1900;

    private final ResourceBundle textes =
            ResourceBundle.getBundle("editeurpanovisu.i18n.PanoVisu", EditeurPanovisu.getLocale());
    private final HotspotHTML hs;
    private final File dossier;
    private File pdf;

    final Dialog<ButtonType> boite = new Dialog<>();
    final ButtonType valider = new ButtonType(textes.getString("editeurHTML.valide"), ButtonBar.ButtonData.OK_DONE);
    private final TextField tfFichier = new TextField();
    final TextField tfTexte = new TextField();
    private final ToggleGroup tgPosition = new ToggleGroup();
    private final Slider slLargeur = new Slider(LARGEUR_MIN, LARGEUR_MAX, 1000);
    private final ColorPicker cpFond = new ColorPicker();
    private final Slider slOpacite = new Slider(0, 1, 1);

    /**
     * @param dossier dossier proposé pour choisir le fichier ; peut être nul
     * @return vrai si la saisie est validée
     */
    static boolean affiche(Window parent, HotspotHTML hs, File dossier) {
        DialoguePDF dialogue = new DialoguePDF(hs, dossier);
        dialogue.boite.initOwner(parent);
        if (dialogue.boite.showAndWait().orElse(null) != dialogue.valider) {
            return false;
        }
        dialogue.enregistre();
        return true;
    }

    /** Le texte saisi, sinon le nom du fichier sans son extension. */
    static String texteParDefaut(String texte, File pdf) {
        return texte != null && !texte.isBlank() ? texte : pdf.getName().replaceFirst("(?i)\\.pdf$", "");
    }

    DialoguePDF(HotspotHTML hs, File dossier) {
        this.hs = hs;
        this.dossier = dossier;
        boite.setTitle(textes.getString("main.legendeHSPDF"));
        boite.setHeaderText(null);
        boite.getDialogPane().getButtonTypes().addAll(valider,
                new ButtonType(textes.getString("editeurHTML.annule"), ButtonBar.ButtonData.CANCEL_CLOSE));
        boite.getDialogPane().setContent(creeFormulaire());

        tfTexte.setText(hs.getStrInfo());
        slLargeur.setValue(hs.getLargeurHTML());
        cpFond.setValue(Color.web(hs.getStrCouleurHTML()));
        slOpacite.setValue(hs.getOpaciteHTML());
        choisit(hs.isPDF() ? new File(hs.getStrFichierPDF()) : null);
    }

    private GridPane creeFormulaire() {
        tfFichier.setEditable(false);
        tfFichier.setPrefWidth(330);
        HBox.setHgrow(tfFichier, Priority.ALWAYS);
        Button btnParcourir = new Button(textes.getString("pdf.parcourir"));
        btnParcourir.setMinWidth(Button.USE_PREF_SIZE);
        btnParcourir.setOnAction(e -> parcourt());

        HBox positions = new HBox(5, position("left", "htmlGauche.png"), position("center", "htmlCentre.png"),
                position("right", "htmlDroite.png"));
        // Un second clic sur la position choisie ne doit pas la retirer.
        tgPosition.selectedToggleProperty().addListener((o, avant, apres) -> {
            if (apres == null) {
                avant.setSelected(true);
            }
        });

        Label lblLargeur = new Label();
        lblLargeur.setMinWidth(60);
        lblLargeur.textProperty().bind(slLargeur.valueProperty().asString(Locale.ROOT, "%.0f px"));
        HBox.setHgrow(slLargeur, Priority.ALWAYS);

        Label lblMobile = new Label(textes.getString("pdf.mobile"));
        lblMobile.setWrapText(true);

        GridPane grille = new GridPane();
        grille.setHgap(12);
        grille.setVgap(12);
        grille.setPadding(new Insets(15));
        ajoute(grille, 0, "pdf.fichier", new HBox(8, tfFichier, btnParcourir));
        ajoute(grille, 1, "main.texteHotspot", tfTexte);
        ajoute(grille, 2, "editeurHTML.position", positions);
        ajoute(grille, 3, "pdf.largeur", new HBox(8, slLargeur, lblLargeur));
        ajoute(grille, 4, "pdf.couleurFond", cpFond);
        ajoute(grille, 5, "editeurHTML.opacite", slOpacite);
        grille.add(lblMobile, 0, 6, 2, 1);
        return grille;
    }

    private void ajoute(GridPane grille, int ligne, String cle, Node champ) {
        Label libelle = new Label(textes.getString(cle));
        libelle.setMinWidth(Label.USE_PREF_SIZE);
        grille.add(libelle, 0, ligne);
        grille.add(champ, 1, ligne);
        GridPane.setHgrow(champ, Priority.ALWAYS);
    }

    private ToggleButton position(String valeur, String icone) {
        String chemin = EditeurPanovisu.getStrRepertAppli() + File.separator + "images" + File.separator + icone;
        ToggleButton bouton = new ToggleButton("", new ImageView(new Image("file:" + chemin, 16, 16, true, true)));
        bouton.setUserData(valeur);
        bouton.setToggleGroup(tgPosition);
        bouton.setSelected(valeur.equals(hs.getStrPositionHTML()));
        return bouton;
    }

    private void parcourt() {
        FileChooser choix = new FileChooser();
        choix.setTitle(textes.getString("pdf.fichier"));
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf", "*.PDF"));
        File depart = pdf != null && pdf.getParentFile() != null && pdf.getParentFile().isDirectory()
                ? pdf.getParentFile() : dossier;
        if (depart != null && depart.isDirectory()) {
            choix.setInitialDirectory(depart);
        }
        File fichier = choix.showOpenDialog(boite.getDialogPane().getScene().getWindow());
        if (fichier != null) {
            choisit(fichier);
        }
    }

    /** Retient le fichier ; un texte vide, ou repris du fichier précédent, suit le nouveau nom. */
    void choisit(File fichier) {
        if (fichier != null) {
            boolean textePropose = pdf != null && tfTexte.getText().equals(texteParDefaut("", pdf));
            tfTexte.setText(texteParDefaut(textePropose ? "" : tfTexte.getText(), fichier));
            tfFichier.setText(fichier.getAbsolutePath());
            tfFichier.positionCaret(tfFichier.getLength());
        }
        pdf = fichier;
        boite.getDialogPane().lookupButton(valider).setDisable(fichier == null);
    }

    void enregistre() {
        hs.setStrFichierPDF(pdf.getAbsolutePath());
        hs.setStrInfo(texteParDefaut(tfTexte.getText(), pdf));
        hs.setStrPositionHTML(tgPosition.getSelectedToggle() == null ? "center"
                : tgPosition.getSelectedToggle().getUserData().toString());
        hs.setLargeurHTML(Math.rint(slLargeur.getValue()));
        hs.setStrCouleurHTML("#" + cpFond.getValue().toString().substring(2, 8));
        hs.setOpaciteHTML(slOpacite.getValue());
    }
}
