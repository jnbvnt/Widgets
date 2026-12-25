package io.github.jnbvnt.stocks;

import static org.junit.Assert.*;

import java.time.Instant;
import java.util.List;
import org.junit.Test;

/** All names and values are fictitious. */
public class StocksTest {
    private static final long NOW = Instant.parse("2030-01-10T12:00:00Z").toEpochMilli();

    private static String item(String title, String day) {
        return "<item><title>" + title + " - Journal</title><link>https://news.google.com/rss/articles/x</link><pubDate>" + day + " Jan 2030 08:00:00 GMT</pubDate><source url=\"https://example.com\">Journal</source></item>";
    }

    private static List<Feed.Item> read(String... items) { return Feed.read("<rss><channel>" + String.join("", items) + "</channel></rss>", "Acme", NOW, 2); }

    @Test public void readsNumbers() {
        assertEquals(125.5, Fmt.parse("125,50"), 0);
        assertEquals(125.5, Fmt.parse("125.50"), 0);
        assertEquals(1250.75, Fmt.parse("1.250,75"), 0);
        assertEquals(1250.75, Fmt.parse("1,250.75"), 0);
        assertEquals(-1, Fmt.parse("abc"), 0);
        assertEquals(-1, Fmt.parse(""), 0);
    }

    @Test public void drawsEachSignWithEqualRows() {
        for (char c : "0123456789+\u2212,. %\u20AC".toCharArray()) {
            String[] rows = Led.rows("" + c);
            assertEquals(7, rows.length);
            for (String r : rows) assertEquals(rows[0].length(), r.length());
        }
        assertNull(Led.rows("abc"));
    }

    @Test public void cleansATitleAndFindsItsKind() {
        Feed.Item n = read(item("Acme d&#233;croche un contrat &amp; recrute", "Thu, 10")).get(0);
        assertEquals("Acme d\u00E9croche un contrat & recrute", n.title);
        assertEquals("Journal", n.source);
        assertEquals("Contrat", n.kind);
    }

    @Test public void keepsTheBestItemsUpToTheLimit() {
        List<Feed.Item> all = read(
            item("Acme ouvre un bureau", "Thu, 10"),
            item("Acme signe un contrat important", "Wed, 09"),
            item("Acme relance son dividende annuel", "Tue, 08"));
        assertEquals(2, all.size());
        assertEquals("Contrat", all.get(0).kind);
    }

    @Test public void dropsOldForeignAndDoubleItems() {
        List<Feed.Item> all = read(
            item("Acme annonce une nouvelle usine europ\u00E9enne", "Thu, 10"),
            item("Acme annonce une nouvelle usine europ\u00E9enne demain", "Wed, 09"),
            item("Acme ouvre un bureau", "Tue, 01"),
            item("Globex ouvre un bureau", "Thu, 10"));
        assertEquals(1, all.size());
    }
}
