package editeurpanovisu;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * Classe de remplacement pour jfxtras.labs.scene.control.BigDecimalField
 * qui n'est plus disponible dans les versions récentes de JFXtras.
 * 
 * Cette classe étend TextField et fournit une validation pour les BigDecimal.
 * 
 * @author Laurent Lang (Migration Java 25)
 */
public class BigDecimalField extends TextField {
    
    private final DecimalFormat format;
    private BigDecimal minValue = null;
    private BigDecimal maxValue = null;
    private final ObjectProperty<BigDecimal> number = new SimpleObjectProperty<>(BigDecimal.ZERO);
    
    /**
     * Constructeur par défaut
     */
    public BigDecimalField() {
        this(new DecimalFormat("0.##"));
    }
    
    /**
     * Constructeur avec format personnalisé
     * @param format Format décimal à utiliser
     */
    public BigDecimalField(DecimalFormat format) {
        super();
        this.format = format;
        setupTextField();
    }
    
    /**
     * Constructeur avec valeur initiale
     * @param initialValue Valeur initiale
     */
    public BigDecimalField(BigDecimal initialValue) {
        this();
        setNumber(initialValue);
    }
    
    /**
     * Configure le TextField avec validation
     */
    private void setupTextField() {
        // Désactivation temporaire du TextFormatter qui bloque l'affichage
        // Le TextFormatter sera réactivé plus tard si nécessaire
        
        // Validation à la perte de focus
        this.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
            if (!isNowFocused) {
                validateAndFormat();
            }
        });
        
        // Permettre uniquement les caractères numériques lors de la saisie. La virgule doit être
        // acceptée : c'est elle qu'écrit le format en français, et un texte refusé laisse le champ vide.
        this.textProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null && !newValue.matches("-?[0-9]*[.,]?[0-9]*")) {
                setText(oldValue);
            }
        });
    }
    
    /**
     * Valide et formate la saisie. Un champ que l'utilisateur n'a pas modifié garde sa valeur exacte ;
     * une saisie vide ou illisible est abandonnée et la valeur précédente est affichée de nouveau.
     */
    void validateAndFormat() {
        String text = getText();
        if (format.format(number.get()).equals(text)) {
            return;
        }
        try {
            BigDecimal value = new BigDecimal(text.replace(',', '.'));
            
            // Vérifier les limites
            if (minValue != null && value.compareTo(minValue) < 0) {
                value = minValue;
            }
            if (maxValue != null && value.compareTo(maxValue) > 0) {
                value = maxValue;
            }
            number.set(value);
        } catch (NumberFormatException | NullPointerException saisieIllisible) {
            // la valeur précédente est conservée
        }
        setText(format.format(number.get()));
    }
    
    /**
     * Obtient la propriété du nombre
     * @return La propriété ObjectProperty
     */
    public ObjectProperty<BigDecimal> numberProperty() {
        return number;
    }
    
    /**
     * Obtient la valeur BigDecimal
     * @return La valeur ou null si invalide
     */
    public BigDecimal getNumber() {
        return number.get();
    }
    
    /**
     * Définit la valeur BigDecimal
     * @param value La nouvelle valeur
     */
    public void setNumber(BigDecimal value) {
        if (value != null) {
            number.set(value);
            String formatted = format.format(value);
            // Contourner le TextFormatter en utilisant Platform.runLater
            javafx.application.Platform.runLater(() -> {
                this.setText(formatted);
                this.positionCaret(formatted.length());
            });
        } else {
            number.set(BigDecimal.ZERO);
            javafx.application.Platform.runLater(() -> this.setText(format.format(BigDecimal.ZERO)));
        }
    }
    
    /**
     * Définit la valeur minimale
     * @param minValue Valeur minimale
     */
    public void setMinValue(BigDecimal minValue) {
        this.minValue = minValue;
    }
    
    /**
     * Définit la valeur maximale
     * @param maxValue Valeur maximale
     */
    public void setMaxValue(BigDecimal maxValue) {
        this.maxValue = maxValue;
    }
    
    /**
     * Obtient le format utilisé
     * @return Le format décimal
     */
    public DecimalFormat getFormat() {
        return format;
    }
}
