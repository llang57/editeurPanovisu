package editeurpanovisu;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Chemins des fichiers cités dans le texte d'un projet .pvu : relatifs dans le fichier, absolus en
 * mémoire. Sans dépendance à JavaFX.
 *
 * @see <a href="https://github.com/llang57/editeurPanovisu/discussions/19">discussion #19</a>
 */
final class ReferencesProjet {

    static final String PANOS = "panos";
    static final String IMAGES = "images";
    static final String BARRE = "barre";
    static final String PDF = "pdf";

    private static final String[] CODES = {"&lbrack", "&rbrack", "&pv", "&sp"};
    private static final String[] CARACTERES = {"[", "]", ";", " "};

    private static final Pattern PANORAMIQUE = Pattern.compile("(\\[Panoramique=>fichier:)([^;\\]\\n]*)");
    private static final Pattern HOTSPOT_PDF = Pattern.compile(
            "(\\[hotspotHTML==>[^\\n]*?;fichierPDF:)([^;\\]\\n]*)");
    /** Champs « clé:valeur; ». Un « ] » dans le nom du fichier n'est pas pris pour la fin du bloc. */
    private static final Pattern CHAMP = Pattern.compile(
            "(\\[hotspotImage==>[^\\n]*?;urlImg:|\\[imageDiapo==>fichierImage:|\\[Plan=>lienImage:)"
            + "([^;\\n]*?)(?=;|\\]?$)", Pattern.MULTILINE);
    /** Modèle d'interface ; « strFenetreInfoImage » y est écrit avec une espace avant le « = ». */
    private static final Pattern INTERFACE = Pattern.compile(
            "^(<image=|strFenetreInfoImage ?=|strFenetreAideImage ?=)([^#\\n]*)", Pattern.MULTILINE);
    private static final Pattern BARRE_PERSO = Pattern.compile(
            "^(strLienImageBarrePersonnalisee=)([^\\n]*)", Pattern.MULTILINE);
    private static final Pattern PAGE_HTML = Pattern.compile("(?s)\\[pageHTML=>.*?\\n\\](?=\\n|$)");
    private static final Pattern IMAGE_HTML = Pattern.compile("^(imagePath:)([^\\n]+)", Pattern.MULTILINE);
    private static final Pattern ABSOLU = Pattern.compile("^(?:[A-Za-z]:)?[\\\\/].*", Pattern.DOTALL);

    /** Texte aux chemins absolus, et chemins des fichiers qui n'ont pas été retrouvés. */
    record Lecture(String texte, Set<String> introuvables) {
    }

    private ReferencesProjet() {
    }

    static String encode(String fichier) {
        for (int i = 0; i < CODES.length; i++) {
            fichier = fichier.replace(CARACTERES[i], CODES[i]);
        }
        return fichier;
    }

    static String decode(String fichier) {
        for (int i = 0; i < CODES.length; i++) {
            fichier = fichier.replace(CODES[i], CARACTERES[i]);
        }
        return fichier;
    }

    /**
     * Remplace chaque chemin du projet.
     *
     * @param conversion reçoit la catégorie ({@link #PANOS}, {@link #IMAGES}, {@link #BARRE}, {@link #PDF}) et le chemin
     */
    static String transforme(String texte, BinaryOperator<String> conversion) {
        BinaryOperator<String> sure = (categorie, chemin)
                -> chemin.isBlank() || chemin.equals("null") ? chemin : conversion.apply(categorie, chemin);
        texte = remplace(PANORAMIQUE, texte, chemin -> encode(sure.apply(PANOS, decode(chemin))));
        texte = remplace(HOTSPOT_PDF, texte, chemin -> encode(sure.apply(PDF, decode(chemin))));
        texte = remplace(CHAMP, texte, chemin -> sure.apply(IMAGES, chemin));
        texte = remplace(INTERFACE, texte, chemin -> sure.apply(IMAGES, chemin));
        texte = remplace(BARRE_PERSO, texte, chemin -> sure.apply(BARRE, chemin));
        return PAGE_HTML.matcher(texte).replaceAll(
                page -> Matcher.quoteReplacement(transformePage(page.group(), sure)));
    }

    private static String remplace(Pattern motif, String texte, UnaryOperator<String> conversion) {
        return motif.matcher(texte).replaceAll(
                m -> Matcher.quoteReplacement(m.group(1) + conversion.apply(m.group(2))));
    }

    /** Le chemin d'une image est écrit deux fois : ligne « imagePath: » et attribut src du texte. */
    private static String transformePage(String page, BinaryOperator<String> conversion) {
        Map<String, String> sources = new LinkedHashMap<>();
        page = remplace(IMAGE_HTML, page, ancien -> {
            String nouveau = conversion.apply(IMAGES, ancien);
            sources.put(source(ancien), source(nouveau));
            return nouveau;
        });
        if (sources.isEmpty()) {
            return page;
        }
        // Une seule passe, le plus long d'abord : un remplacement n'en défait pas un autre.
        Pattern toutes = Pattern.compile(sources.keySet().stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .map(Pattern::quote).collect(Collectors.joining("|")));
        return toutes.matcher(page).replaceAll(m -> Matcher.quoteReplacement(sources.get(m.group())));
    }

    private static String source(String chemin) {
        return ("file:////" + chemin).replace(":", "&dp").replace(";", "&pv");
    }

    /** Pour l'enregistrement : les fichiers rangés sous le dossier du projet deviennent relatifs. */
    static String ecrit(String texte, Path dossier) {
        Path base = dossier.toAbsolutePath().normalize();
        return transforme(texte, (categorie, chemin) -> relatif(chemin, base));
    }

    private static String relatif(String chemin, Path base) {
        try {
            Path fichier = Path.of(chemin).normalize();
            if (fichier.startsWith(base) && !fichier.equals(base)) {
                return base.relativize(fichier).toString().replace(File.separatorChar, '/');
            }
        } catch (InvalidPathException ex) {
            // Chemin d'un autre système : il est gardé tel quel.
        }
        return chemin;
    }

    /** Pour l'ouverture : tous les chemins redeviennent absolus, avec le séparateur du système. */
    static Lecture lit(String texte, Path dossier) {
        Path base = dossier.toAbsolutePath().normalize();
        Set<String> introuvables = new TreeSet<>();
        String resultat = transforme(texte, (categorie, chemin) -> {
            String trouve = absolu(chemin, base);
            if (!existe(trouve)) {
                introuvables.add(trouve);
            }
            return trouve;
        });
        return new Lecture(resultat, introuvables);
    }

    private static String absolu(String chemin, Path base) {
        if (existe(chemin) && ABSOLU.matcher(chemin).matches()) {
            return chemin;
        }
        String[] segments = chemin.split("[\\\\/]+");
        try {
            if (!ABSOLU.matcher(chemin).matches()) {
                Path fichier = base.resolve(String.join(File.separator, segments)).normalize();
                return !Files.isRegularFile(fichier) && existe(chemin) ? chemin : fichier.toString();
            }
            // Projet déplacé : la fin du chemin est cherchée dans son dossier, la plus longue d'abord.
            for (int i = 1; i < segments.length; i++) {
                Path fichier = base;
                for (int j = i; j < segments.length; j++) {
                    fichier = fichier.resolve(segments[j]);
                }
                if (fichier.normalize().startsWith(base) && Files.isRegularFile(fichier)) {
                    return fichier.normalize().toString();
                }
            }
        } catch (InvalidPathException ex) {
            // Chemin impossible sur ce système : il sera signalé comme introuvable.
        }
        return chemin;
    }

    private static boolean existe(String chemin) {
        try {
            return Files.isRegularFile(Path.of(chemin));
        } catch (InvalidPathException ex) {
            return false;
        }
    }
}
