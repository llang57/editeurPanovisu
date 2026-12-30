/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package editeurpanovisu;

import static editeurpanovisu.EditeurHTML.copieFichierRepertoire;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.scene.image.Image;

/**
 *
 * @author LANG Laurent
 */
public class HotspotHTML {

    private double longitude, latitude;
    private String strInfo = "";
    private boolean bAnime = false;
    private String strTypeAnimation = "none"; // Type d'animation: none, pulse, rotation, etc.
    private boolean bAgranditSurvol = false;
    private String strCouleurPerso = ""; // Couleur personnalisée pour ce hotspot (vide = utiliser la couleur par défaut)
    private String strFichierImage = ""; // Nom du fichier d'icône personnalisée
    private String strNomIconeSource = ""; // Nom du fichier d'icône source original (avant coloration)
    private int iTailleHotspot = 32; // Taille du hotspot en pixels (par défaut 32)
    private Image imgIconeSource;  // Image source pour ce hotspot spécifique
    private String strURLExterieure = "";
    private boolean bLienExterieur = true;
    private String strFichierPDF = ""; // PDF ouvert par le hotspot ; vide pour une page HTML
    private double opaciteHTML = 1;
    private String strTexteHTML = "";
    private double largeurHTML = 1000;
    private String strPositionHTML = "center";
    private String strCouleurHTML = "#aaaaff";
    private String strCouleurTexteHTML = "#000000"; // Couleur du texte de la page HTML
    private String strThemeHTML = "Défaut (simple)"; // Thème CSS pour la page HTML
    private ImageEditeurHTML[] imagesEditeur = new ImageEditeurHTML[50];
    private int iNombreImages = 0;

    /**
     *
     * @param longit
     * @param latit
     */
    public void HotSpot(Number longit, Number latit) {
        this.setLongitude((double) longit);
        this.setLatitude((double) latit);
        this.setAnime(false);
        setStrURLExterieure("");
        this.setStrInfo("");
    }

    /**
     * Retourne la valeur de longitude.
     *
     * @return the longitude
     */
    public double getLongitude() {
        return longitude;
    }

    /**
     * Définit la valeur de longitude.
     *
     * @param longitude the longitude to set
     */
    public void setLongitude(Number longitude) {
        this.longitude = (double) longitude;
    }

    /**
     * Retourne la valeur de latitude.
     *
     * @return the latitude
     */
    public double getLatitude() {
        return latitude;
    }

    /**
     * Définit la valeur de latitude.
     *
     * @param latitude the latitude to set
     */
    public void setLatitude(Number latitude) {
        this.latitude = (double) latitude;
    }

    /**
     * Retourne la valeur de info.
     *
     * @return the info
     */
    public String getStrInfo() {
        return strInfo;
    }

    /**
     * Définit la valeur de info.
     *
     * @param strInfo the info to set
     */
    public void setStrInfo(String strInfo) {
        this.strInfo = strInfo;
    }

    /**
     * Retourne la valeur de anime.
     *
     * @return the anime
     */
    public boolean isAnime() {
        return bAnime;
    }

    /**
     * Définit la valeur de anime.
     *
     * @param anime the anime to set
     */
    public void setAnime(boolean anime) {
        this.bAnime = anime;
        // Synchronisation avec strTypeAnimation
        if (anime) {
            if (strTypeAnimation.equals("none")) {
                strTypeAnimation = "pulse"; // Animation par défaut
            }
        } else {
            strTypeAnimation = "none";
        }
    }

    /**
     * @return le type d'animation
     */
    public String getStrTypeAnimation() {
        return strTypeAnimation;
    }

    /**
     * @param strTypeAnimation le type d'animation à définir
     */
    public void setStrTypeAnimation(String strTypeAnimation) {
        this.strTypeAnimation = strTypeAnimation;
        // Synchronisation avec bAnime
        this.bAnime = !strTypeAnimation.equals("none");
    }

    /**
     * Retourne la valeur de agranditSurvol.
     *
     * @return the agranditSurvol
     */
    public boolean isAgranditSurvol() {
        return bAgranditSurvol;
    }

    /**
     * Définit la valeur de agranditSurvol.
     *
     * @param bAgranditSurvol the agranditSurvol to set
     */
    public void setAgranditSurvol(boolean bAgranditSurvol) {
        this.bAgranditSurvol = bAgranditSurvol;
    }

    /**
     * Retourne la valeur de strURLExterieure.
     *
     * @return the strURLExterieure
     */
    public String getStrURLExterieure() {
        return strURLExterieure;
    }

    /**
     * Définit la valeur de strURLExterieure.
     *
     * @param strURLExterieure the strURLExterieure to set
     */
    public void setStrURLExterieure(String strURLExterieure) {
        this.strURLExterieure = strURLExterieure;
    }

    /**
     * Retourne la valeur de bLienExterieur.
     *
     * @return the bLienExterieur
     */
    public boolean isbLienExterieur() {
        return bLienExterieur;
    }

    /**
     * Définit la valeur de bLienExterieur.
     *
     * @param bLienExterieur the bLienExterieur to set
     */
    public void setbLienExterieur(boolean bLienExterieur) {
        this.bLienExterieur = bLienExterieur;
    }

    /** @return true si le hotspot ouvre un PDF plutôt qu'une page HTML */
    public boolean isPDF() {
        return !strFichierPDF.isEmpty();
    }

    /** @return chemin du PDF ouvert par le hotspot, vide pour une page HTML */
    public String getStrFichierPDF() {
        return strFichierPDF;
    }

    /** @param strFichierPDF chemin du PDF ; le hotspot n'a alors pas de page HTML interne */
    public void setStrFichierPDF(String strFichierPDF) {
        this.strFichierPDF = strFichierPDF == null ? "" : strFichierPDF;
        if (isPDF()) {
            bLienExterieur = true;
        }
    }

    /**
     * Retourne la valeur de opaciteHTML.
     *
     * @return the opaciteHTML
     */
    public double getOpaciteHTML() {
        return opaciteHTML;
    }

    /**
     * Définit la valeur de opaciteHTML.
     *
     * @param opaciteHTML the opaciteHTML to set
     */
    public void setOpaciteHTML(double opaciteHTML) {
        this.opaciteHTML = opaciteHTML;
    }

    /**
     * Retourne la valeur de strTexteHTML.
     *
     * @return the strTexteHTML
     */
    public String getStrTexteHTML() {
        return strTexteHTML;
    }

    /**
     * Définit la valeur de strTexteHTML.
     *
     * @param strTexteHTML the strTexteHTML to set
     */
    public void setStrTexteHTML(String strTexteHTML) {
        this.strTexteHTML = strTexteHTML;
    }

    /**
     * Retourne la valeur de largeurHTML.
     *
     * @return the largeurHTML
     */
    public double getLargeurHTML() {
        return largeurHTML;
    }

    /**
     * Définit la valeur de largeurHTML.
     *
     * @param largeurHTML the largeurHTML to set
     */
    public void setLargeurHTML(double largeurHTML) {
        this.largeurHTML = largeurHTML;
    }

    /**
     * Retourne la valeur de strPositionHTML.
     *
     * @return the strPositionHTML
     */
    public String getStrPositionHTML() {
        return strPositionHTML;
    }

    /**
     * Définit la valeur de strPositionHTML.
     *
     * @param strPositionHTML the strPositionHTML to set
     */
    public void setStrPositionHTML(String strPositionHTML) {
        this.strPositionHTML = strPositionHTML;
    }

    /**
     * Retourne la valeur de strCouleurHTML.
     *
     * @return the strCouleurHTML
     */
    public String getStrCouleurHTML() {
        return strCouleurHTML;
    }

    /**
     * Définit la valeur de strCouleurHTML.
     *
     * @param strCouleurHTML the strCouleurHTML to set
     */
    public void setStrCouleurHTML(String strCouleurHTML) {
        this.strCouleurHTML = strCouleurHTML;
    }

    /**
     * Retourne la valeur de strCouleurTexteHTML.
     *
     * @return the strCouleurTexteHTML
     */
    public String getStrCouleurTexteHTML() {
        return strCouleurTexteHTML;
    }

    /**
     * Définit la valeur de strCouleurTexteHTML.
     *
     * @param strCouleurTexteHTML the strCouleurTexteHTML to set
     */
    public void setStrCouleurTexteHTML(String strCouleurTexteHTML) {
        this.strCouleurTexteHTML = strCouleurTexteHTML;
    }

    /**
     * Retourne la valeur de strThemeHTML.
     *
     * @return the strThemeHTML
     */
    public String getStrThemeHTML() {
        return strThemeHTML;
    }

    /**
     * Définit la valeur de strThemeHTML.
     *
     * @param strThemeHTML the strThemeHTML to set
     */
    public void setStrThemeHTML(String strThemeHTML) {
        this.strThemeHTML = strThemeHTML;
    }

    /**
     * Retourne la valeur de imagesEditeur.
     *
     * @return the imagesEditeur
     */
    public ImageEditeurHTML[] getImagesEditeur() {
        return imagesEditeur;
    }

    /**
     * Définit la valeur de imagesEditeur.
     *
     * @param imagesEditeur the imagesEditeur to set
     */
    public void setImagesEditeur(ImageEditeurHTML[] imagesEditeur) {
        this.imagesEditeur = imagesEditeur;
    }

    /**
     * Retourne la valeur de iNombreImages.
     *
     * @return the iNombreImages
     */
    public int getiNombreImages() {
        return iNombreImages;
    }

    /**
     * Définit la valeur de iNombreImages.
     *
     * @param iNombreImages the iNombreImages to set
     */
    public void setiNombreImages(int iNombreImages) {
        this.iNombreImages = iNombreImages;
    }

    /**
     * Génère le fichier HTML du hotspot dans le répertoire de destination
     * 
     * <p>Crée la structure nécessaire (répertoires, fichier HTML, images)
     * pour le hotspot HTML personnalisé.</p>
     * 
     * @param strPageHTML Chemin du répertoire de destination
     */
    public void creeHTML(String strPageHTML) {
        OutputStreamWriter oswFichierHTML = null;
        try {
            String strPageHTMLImages = strPageHTML + File.separator + "/images";
            File filePageHTML = new File(strPageHTML);
            File filePageHTMLImages = new File(strPageHTMLImages);
            if (!filePageHTML.exists()) {
                filePageHTML.mkdirs();
            }
            if (!filePageHTMLImages.exists()) {
                filePageHTMLImages.mkdirs();
            }
            String strContenuHTML = this.getStrTexteHTML();
            File fileIndexHTML = new File(strPageHTML + File.separator + "index.html");
            for (int j = 0; j < this.getiNombreImages(); j++) {
                ImageEditeurHTML img1 = this.getImagesEditeur()[j];
                strContenuHTML = strContenuHTML.replace("file:////" + img1.getStrImagePath(), "images/" + img1.getStrNomImage());
                try {
                    copieFichierRepertoire(img1.getStrImagePath(), strPageHTMLImages);
                } catch (IOException ex) {
                    Logger.getLogger(EditeurHTML.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
            strContenuHTML = strContenuHTML.replace(">", ">\n");
            fileIndexHTML.setWritable(true);
            oswFichierHTML = new OutputStreamWriter(new FileOutputStream(fileIndexHTML), "UTF-8");
            try (BufferedWriter bwFichierHTML = new BufferedWriter(oswFichierHTML)) {
                bwFichierHTML.write(strContenuHTML);

            } catch (IOException ex) {
                Logger.getLogger(EditeurHTML.class.getName()).log(Level.SEVERE, null, ex);
            }
        } catch (UnsupportedEncodingException | FileNotFoundException ex) {
            Logger.getLogger(EditeurHTML.class.getName()).log(Level.SEVERE, null, ex);
        } finally {
            try {
                oswFichierHTML.close();
            } catch (IOException ex) {
                Logger.getLogger(EditeurHTML.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

    }

    /**
     * Retourne la valeur de couleurPerso.
     *
     * @return the couleurPerso
     */
    public String getStrCouleurPerso() {
        return strCouleurPerso;
    }

    /**
     * Définit la valeur de couleurPerso.
     *
     * @param strCouleurPerso the couleurPerso to set (format: "hue;saturation;brightness" ou vide pour couleur par défaut)
     */
    public void setStrCouleurPerso(String strCouleurPerso) {
        this.strCouleurPerso = strCouleurPerso;
    }

    /**
     * Retourne la valeur de strFichierImage.
     *
     * @return the strFichierImage
     */
    public String getStrFichierImage() {
        return strFichierImage;
    }

    /**
     * Définit la valeur de strFichierImage.
     *
     * @param strFichierImage the strFichierImage to set
     */
    public void setStrFichierImage(String strFichierImage) {
        this.strFichierImage = strFichierImage;
    }

    /**
     * Retourne la valeur de imgIconeSource.
     *
     * @return the imgIconeSource
     */
    public Image getImgIconeSource() {
        return imgIconeSource;
    }

    /**
     * Définit la valeur de imgIconeSource.
     *
     * @param imgIconeSource the imgIconeSource to set
     */
    public void setImgIconeSource(Image imgIconeSource) {
        this.imgIconeSource = imgIconeSource;
    }

    /**
     * Retourne la valeur de strNomIconeSource.
     *
     * @return the strNomIconeSource - Nom du fichier d'icône source original
     */
    public String getStrNomIconeSource() {
        return strNomIconeSource;
    }

    /**
     * Définit la valeur de strNomIconeSource.
     *
     * @param strNomIconeSource the strNomIconeSource to set - Nom du fichier d'icône source original
     */
    public void setStrNomIconeSource(String strNomIconeSource) {
        this.strNomIconeSource = strNomIconeSource;
    }

    /**
     * Retourne la valeur de iTailleHotspot.
     *
     * @return the iTailleHotspot - Taille du hotspot en pixels
     */
    public int getTailleHotspot() {
        return iTailleHotspot;
    }

    /**
     * Définit la valeur de iTailleHotspot.
     *
     * @param iTailleHotspot the iTailleHotspot to set - Taille du hotspot en pixels
     */
    public void setTailleHotspot(int iTailleHotspot) {
        this.iTailleHotspot = iTailleHotspot;
    }
}
