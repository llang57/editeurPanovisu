package editeurpanovisu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("En-tête et pied de page de la visite")
class BandePageTest {
    private static final String INDEX = """
            <body>
                    <header>

                    </header>
                    <article style="height : 800px;">
                    </article>
                    <script>
                        $(function() {
                            $(window).resize(function(){
                                $("article").height($(window).height()-17);
                                $("#pano").height($(window).height()-17);
                            })
                            $("article").height($(window).height()-17);
                            $("#pano").height($(window).height()-17);
                        });
                    </script>
            </body>
            """;

    @TempDir Path tmp;

    private static BandePage html(String code) {
        return new BandePage(true, 90, false, code, "", false);
    }

    private static BandePage web(String adresse) {
        return new BandePage(true, 60, true, "", adresse, true);
    }

    @Test
    void relectureDesCaracteresGenants() {
        var bande = new BandePage(true, 120, false,
                "<a href=\"x?a=1;b=2\">[é]</a>\r\n<!-- image=1 # PANO -->", "https://exemple.fr/?q=[1]", true);
        String ligne = bande.ecrit();
        assertTrue(ligne.matches("[\\w,-]*"), ligne);
        assertEquals(bande, BandePage.lit(ligne, BandePage.ENTETE));
    }

    @Test
    void ligneAbimeeOuVideDonneLeDefaut() {
        for (String ligne : new String[]{"", "true", "true,x,false,true,,", "true,80,false,true,*,"}) {
            assertEquals(BandePage.PIED, BandePage.lit(ligne, BandePage.PIED), ligne);
        }
        assertEquals(400, BandePage.lit("true,9999,false,true,,", BandePage.PIED).hauteur());
    }

    @Test
    void adresses() {
        assertEquals(Optional.of("https://www.exemple.fr/a"), web(" www.exemple.fr/a ").adresseWeb());
        assertEquals(Optional.of("http://exemple.fr"), web("http://exemple.fr").adresseWeb());
        assertEquals(Optional.of("https://exemple.fr:8080/a"), web("exemple.fr:8080/a").adresseWeb());
        for (String refusee : new String[]{"", "javascript:alert(1)", "file:///c:/x", "a b.fr"}) {
            assertEquals(Optional.empty(), web(refusee).adresseWeb(), refusee);
            assertFalse(web(refusee).publiee(), refusee);
        }
        assertFalse(html("  ").publiee());
        assertFalse(BandePage.ENTETE.publiee());
    }

    @Test
    void fragmentEtPageComplete() {
        String page = html("<b>Été</b>").pageHTML();
        assertTrue(page.contains("charset=\"utf-8\"") && page.contains("<base target=\"_blank\">")
                && page.contains("<b>Été</b>"), page);
        assertEquals("<!DOCTYPE html><html><head lang=\"fr\"><base target=\"_blank\"><title>x</title></head></html>",
                html("<!DOCTYPE html><html><head lang=\"fr\"><title>x</title></head></html>").pageHTML());
        String avecBase = "<html><head><base href=\"https://a.fr/\"></head></html>";
        assertEquals(avecBase, html(avecBase).pageHTML());
    }

    @Test
    void sansBandeIndexIdentique() {
        assertEquals(INDEX, BandePage.insere(INDEX, BandePage.ENTETE, BandePage.PIED));
        assertEquals(INDEX, BandePage.insere(INDEX, html(""), web("file:///x")));
    }

    @Test
    void bandesDansIndex() {
        String index = BandePage.insere(INDEX, html("<b>x</b>"), web("https://a.fr/?a=1&b=\"PANO$1\""));
        assertFalse(index.contains("$(window).height()-17"), index);
        assertEquals(4, index.split("height\\(hauteurPano\\(\\)\\)", -1).length - 1);
        assertTrue(index.contains("src=\"bandes/entete.html\"") && index.contains("height:90px"), index);
        assertTrue(index.contains("src=\"https://a.fr/?a=1&amp;b=&quot;PANO$1&quot;\""), index);
        assertTrue(index.indexOf("bandeEntete\"") < index.indexOf("<article")
                && index.indexOf("</article>") < index.indexOf("bandePied\""), index);
        assertTrue(index.contains("class=\"bandePage masqueTelephone\" id=\"bandeEntete\""), index);
        assertTrue(index.contains("class=\"bandePage\" id=\"bandePied\""), index);
        // sans cela, une souris relâchée sur une bande laisse tourner le panorama
        assertTrue(index.contains("addEventListener(\"mousedown\"") && index.contains("addEventListener(\"mouseup\""), index);
    }

    @Test
    void publieEtNettoie() throws IOException {
        BandePage.publie(tmp, html("<b>x</b>"), web("a.fr"));
        assertTrue(Files.readString(tmp.resolve("bandes/entete.html")).contains("<b>x</b>"));
        assertFalse(Files.exists(tmp.resolve("bandes/pied.html")));
        BandePage.publie(tmp, BandePage.ENTETE, html("y"));
        assertFalse(Files.exists(tmp.resolve("bandes/entete.html")));
        assertTrue(Files.exists(tmp.resolve("bandes/pied.html")));
    }
}
