package editeurpanovisu;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bande affichée au-dessus ou au-dessous du panorama : code HTML ou page web, dans un cadre isolé.
 *
 * @param page      {@code true} pour une page web, {@code false} pour le code HTML
 * @param telephone affichée aussi sur téléphone
 */
record BandePage(boolean active, int hauteur, boolean page, String html, String adresse, boolean telephone) {

    static final int HAUTEUR_MIN = 20;
    static final int HAUTEUR_MAX = 400;
    static final BandePage ENTETE = new BandePage(false, 80, false, "", "", false);
    static final BandePage PIED = new BandePage(false, 50, false, "", "", false);

    private static final Pattern PAGE_COMPLETE = Pattern.compile("(?is)<html[\\s>]");
    private static final Pattern HEAD = Pattern.compile("(?i)<head(\\s[^>]*)?>");
    private static final Pattern BASE = Pattern.compile("(?i)<base[\\s>]");
    private static final Pattern SCHEMA = Pattern.compile("(?i)^https?://.*");

    private static final String HAUTEUR_ACTUELLE = "$(window).height()-17";
    private static final String HEADER = "        <header>\n\n        </header>\n";
    private static final String FIN_ARTICLE = "        </article>\n";
    private static final String DEBUT_SCRIPT = "            $(function() {\n";

    BandePage {
        hauteur = Math.clamp(hauteur, HAUTEUR_MIN, HAUTEUR_MAX);
    }

    /** Une ligne sans « = », « ; » ni crochet : la lecture du projet les interpréterait. */
    String ecrit() {
        return active + "," + hauteur + "," + page + "," + telephone + "," + code(html) + "," + code(adresse);
    }

    static BandePage lit(String ligne, BandePage defaut) {
        String[] v = ligne.split(",", -1);
        if (v.length != 6) {
            return defaut;
        }
        try {
            return new BandePage(Boolean.parseBoolean(v[0]), Integer.parseInt(v[1]), Boolean.parseBoolean(v[2]),
                    decode(v[4]), decode(v[5]), Boolean.parseBoolean(v[3]));
        } catch (IllegalArgumentException e) {
            return defaut;
        }
    }

    private static String code(String texte) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(texte.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String texte) {
        return new String(Base64.getUrlDecoder().decode(texte), StandardCharsets.UTF_8);
    }

    /** Adresse complète, ou vide si elle n'est pas utilisable dans une visite. */
    Optional<String> adresseWeb() {
        String a = adresse.strip();
        if (a.isEmpty() || a.chars().anyMatch(Character::isWhitespace)) {
            return Optional.empty();
        }
        if (SCHEMA.matcher(a).matches()) {
            return Optional.of(a);
        }
        // « exemple.fr:8080 » n'a pas de schéma, « javascript:… » en a un
        if (a.contains("://") || a.matches("(?i)^[a-z][a-z0-9+-]*:.*")) {
            return Optional.empty();
        }
        return Optional.of("https://" + a);
    }

    boolean publiee() {
        return active && (page ? adresseWeb().isPresent() : !html.isBlank());
    }

    String pageHTML() {
        if (!PAGE_COMPLETE.matcher(html).find()) {
            return "<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n<base target=\"_blank\">\n"
                    + "<style>body{margin:0;font-family:Verdana,Arial,sans-serif}</style>\n</head>\n<body>\n"
                    + html + "\n</body>\n</html>\n";
        }
        Matcher head = HEAD.matcher(html);
        return BASE.matcher(html).find() || !head.find() ? html
                : html.substring(0, head.end()) + "<base target=\"_blank\">" + html.substring(head.end());
    }

    static void publie(Path dossierVisite, BandePage entete, BandePage pied) throws IOException {
        ecritPage(dossierVisite.resolve("bandes/entete.html"), entete);
        ecritPage(dossierVisite.resolve("bandes/pied.html"), pied);
    }

    private static void ecritPage(Path fichier, BandePage bande) throws IOException {
        if (bande.publiee() && !bande.page) {
            Files.createDirectories(fichier.getParent());
            Files.writeString(fichier, bande.pageHTML());
        } else {
            Files.deleteIfExists(fichier);
        }
    }

    /** Ajoute les bandes à la page de la visite ; sans bande publiée, la page est rendue telle quelle. */
    static String insere(String index, BandePage entete, BandePage pied) {
        if (!entete.publiee() && !pied.publiee()) {
            return index;
        }
        return index
                .replace(HEADER, STYLE + entete.cadre("bandeEntete", "bandes/entete.html"))
                .replace(FIN_ARTICLE, FIN_ARTICLE + pied.cadre("bandePied", "bandes/pied.html"))
                .replace(DEBUT_SCRIPT, FONCTION + DEBUT_SCRIPT)
                .replace(HAUTEUR_ACTUELLE, "hauteurPano()");
    }

    /** Cadre de la bande, vide si elle n'est pas publiée. */
    String cadre(String id, String fichier) {
        if (!publiee()) {
            return "";
        }
        String source = page ? adresseWeb().orElseThrow() : fichier;
        return "        <iframe class=\"bandePage" + (telephone ? "" : " masqueTelephone") + "\" id=\"" + id
                + "\" src=\"" + source.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")
                + "\" style=\"width:100%; border:0; background:#fff; height:" + hauteur + "px\"></iframe>\n";
    }

    private static final String STYLE = """
                    <style>
                        .bandePage { display: block; }
                        @media (max-width: 767px), (max-height: 500px) and (pointer: coarse) {
                            .bandePage.masqueTelephone { display: none; }
                        }
                    </style>
            """;

    private static final String FONCTION = """
                        function hauteurPano() {
                            var hauteur = $(window).height() - 17;
                            $(".bandePage:visible").each(function () { hauteur -= $(this).outerHeight(); });
                            return Math.max(hauteur, 100);
                        }
                        // Relâcher la souris sur un cadre ne préviendrait pas la visite : le panorama tournerait sans fin.
                        window.addEventListener("mousedown", function () { $(".bandePage").css("pointer-events", "none"); }, true);
                        window.addEventListener("mouseup", function () { $(".bandePage").css("pointer-events", ""); }, true);
            """;
}
