package io.github.jnbvnt.stocks;

import java.text.Normalizer;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Filters and sorts an RSS feed from Google News or Bing News. Plain Java, no Android. */
final class Feed {
    static final long DAY = 86400000L;

    static final class Item {
        String share, title, source, url, kind;
        long at;
        double score;
    }

    // What makes a headline interesting. The first pattern that matches gives its name
    private static final String[][] KINDS = {
        {"Résultats", "resultat|benefice|chiffre d.affaires|perte nette|prevision|avertissement|trimestr|semestr"},
        {"Rachat", "acquisition|acquiert|rachet|rachat|\\bopa\\b|fusion|cession|\\bcede\\b"},
        {"Contrat", "contrat|commande|partenariat|accord"},
        {"Dividende", "dividende"},
        {"Analystes", "objectif de cours|releve|abaisse|recommandation|\\banalyste|degrade"},
        {"Justice", "proces|amende|enquete|justice|plainte|sanction"},
        {"Direction", "\\bpdg\\b|directeur general|demission|nomme|greve|licenciement|suppressions? de postes"},
        {"Cours", "bondit|s.envole|plonge|chute|record|devisse|flambe"},
    };
    private static final Pattern NOISE = Pattern.compile("actions propres|droits de vote|turbos?\\b|warrants?\\b|analyse technique|comment acheter|en direct|declaration des transactions|horoscope");
    private static final Pattern ENTITY = Pattern.compile("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);");

    static String flat(String t) {
        return Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replace('’', '\'').replace('`', '\'');
    }

    static String plain(String t) {
        t = Pattern.compile("<!\\[CDATA\\[(.*?)]]>", Pattern.DOTALL).matcher(t).replaceAll("$1");
        Matcher m = ENTITY.matcher(t);
        StringBuilder b = new StringBuilder();
        while (m.find()) m.appendReplacement(b, Matcher.quoteReplacement(entity(m.group(1), m.group())));
        return m.appendTail(b).toString().replaceAll("[\\s\\u00A0]+", " ").trim();
    }

    private static String entity(String c, String all) {
        try {
            if (c.startsWith("#x") || c.startsWith("#X")) return new String(Character.toChars(Integer.parseInt(c.substring(2), 16)));
            if (c.startsWith("#")) return new String(Character.toChars(Integer.parseInt(c.substring(1))));
        } catch (IllegalArgumentException e) { return ""; }
        switch (c.toLowerCase(Locale.ROOT)) {
            case "amp": return "&";
            case "lt": return "<";
            case "gt": return ">";
            case "quot": return "\"";
            case "apos": return "'";
            case "nbsp": return " ";
            default: return all;
        }
    }

    private static String tag(String xml, String name) {
        Matcher m = Pattern.compile("<" + name + "(?:\\s[^>]*)?>(.*?)</" + name + ">", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(xml);
        return m.find() ? plain(m.group(1)) : "";
    }

    static boolean isFeed(String xml) { return Pattern.compile("<rss|<channel", Pattern.CASE_INSENSITIVE).matcher(xml).find(); }

    static List<Item> read(String xml, String share, long now, int most) {
        String[] raw = xml.split("(?i)<item>");
        String key = flat(share);
        List<Set<String>> seen = new ArrayList<>();
        List<Item> out = new ArrayList<>();
        for (int i = 1; i < raw.length; i++) {
            Item n = new Item();
            n.source = tag(raw[i], "source");
            if (n.source.isEmpty()) n.source = tag(raw[i], "News:Source");
            n.title = tag(raw[i], "title");
            String end = " - " + n.source;
            if (!n.source.isEmpty() && n.title.endsWith(end)) n.title = n.title.substring(0, n.title.length() - end.length());
            n.url = tag(raw[i], "link").replaceFirst("^http:", "https:");
            try { n.at = ZonedDateTime.parse(tag(raw[i], "pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli(); } catch (RuntimeException e) { continue; }
            String t = flat(n.title);
            if (t.isEmpty() || n.at < now - 7 * DAY || !t.contains(key) || NOISE.matcher(t).find()) continue;
            if (!n.url.startsWith("https://news.google.com/") && !n.url.startsWith("https://www.bing.com/")) continue;
            Set<String> words = new HashSet<>();
            for (String w : t.split("[^a-z0-9]+")) if (w.length() > 3) words.add(w);
            if (known(seen, words)) continue;   // the same story on two sites shows one time
            seen.add(words);
            n.share = share;
            n.kind = "";
            for (String[] k : KINDS) if (Pattern.compile(k[1]).matcher(t).find()) { n.kind = k[0]; break; }
            n.score = (n.kind.isEmpty() ? 0 : 1.5) - (now - n.at) / (double) DAY;
            out.add(n);
        }
        out.sort((a, b) -> Double.compare(b.score, a.score));
        if (out.size() > most) out = new ArrayList<>(out.subList(0, most));
        for (int i = 0; i < out.size(); i++) out.get(i).score -= 0.4 * i;   // prevents ten headlines in a row about the same share
        return out;
    }

    private static boolean known(List<Set<String>> seen, Set<String> words) {
        for (Set<String> s : seen) {
            int both = 0;
            for (String w : words) if (s.contains(w)) both++;
            if (both > 0 && both >= 0.6 * Math.min(s.size(), words.size())) return true;
        }
        return false;
    }

    private Feed() {}
}
