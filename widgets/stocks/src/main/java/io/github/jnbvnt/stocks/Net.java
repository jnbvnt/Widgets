package io.github.jnbvnt.stocks;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Prices (Yahoo Finance) and headlines (Google News, with Bing News as backup). Do not call on the main thread. */
final class Net {
    private static final String[] YAHOO = {"https://query1.finance.yahoo.com", "https://query2.finance.yahoo.com"};
    private static final int MOST = 3_000_000;

    static final class Quote { double price, prev; String cur; }

    static String enc(String t) {
        try { return URLEncoder.encode(t, "UTF-8").replace("+", "%20"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }

    private static String get(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try {
            h.setConnectTimeout(12000);
            h.setReadTimeout(12000);
            h.setRequestProperty("User-Agent", "StocksWidget/1.0 (Android)");
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            try (InputStream in = h.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] b = new byte[16384];
                for (int n; (n = in.read(b)) > 0; ) {
                    out.write(b, 0, n);
                    if (out.size() > MOST) throw new IOException("too long");
                }
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally { h.disconnect(); }
    }

    private static JSONObject yahoo(String path) throws IOException {
        IOException last = null;
        for (String host : YAHOO) {
            try { return new JSONObject(get(host + path)); } catch (IOException e) { last = e; } catch (JSONException e) { last = new IOException(e); }
        }
        throw last;
    }

    static Quote quote(String sym) throws IOException {
        JSONObject chart = yahoo("/v8/finance/chart/" + enc(sym) + "?interval=1d&range=1d").optJSONObject("chart");
        JSONArray result = chart == null ? null : chart.optJSONArray("result");
        JSONObject one = result == null ? null : result.optJSONObject(0), m = one == null ? null : one.optJSONObject("meta");
        double price = m == null ? 0 : m.optDouble("regularMarketPrice", 0);
        if (!(price > 0)) throw new IOException("no price");
        Quote q = new Quote();
        String cur = m.optString("currency", "EUR"), whole = whole(cur);
        int by = whole.equals(cur) ? 1 : 100;
        q.price = price / by;
        q.prev = m.optDouble("chartPreviousClose", price) / by;
        q.cur = whole;
        return q;
    }

    /** Some exchanges quote in cents: London, Tel Aviv, Johannesburg. */
    private static String whole(String cur) {
        switch (cur) {
            case "GBp": case "GBX": return "GBP";
            case "ILA": return "ILS";
            case "ZAc": return "ZAR";
            default: return cur;
        }
    }

    /** The exact ticker, else Paris, else the first result. null: nothing found. */
    static String[] find(String q) throws IOException {
        JSONArray list = yahoo("/v1/finance/search?q=" + enc(q) + "&quotesCount=8&newsCount=0").optJSONArray("quotes");
        JSONObject first = null, paris = null;
        for (int i = 0; list != null && i < list.length(); i++) {
            JSONObject x = list.optJSONObject(i);
            if (x == null) continue;
            String sym = x.optString("symbol"), type = x.optString("quoteType");
            if (sym.isEmpty() || !(type.equals("EQUITY") || type.equals("ETF") || type.equals("MUTUALFUND"))) continue;
            if (sym.equalsIgnoreCase(q)) return pair(x);
            if (first == null) first = x;
            if (paris == null && sym.endsWith(".PA") && type.equals(first.optString("quoteType"))) paris = x;
        }
        JSONObject hit = paris != null ? paris : first;
        return hit == null ? null : pair(hit);
    }

    private static String[] pair(JSONObject x) {
        String sym = x.optString("symbol");
        return new String[] {sym, x.optString("shortname", x.optString("longname", sym))};
    }

    static List<Feed.Item> news(String share, long now, int most) throws IOException {
        try {
            return feed("https://news.google.com/rss/search?q=" + enc("\"" + share + "\" (bourse OR action OR résultats OR contrat OR dividende OR acquisition) when:7d") + "&hl=fr&gl=FR&ceid=FR:fr", share, now, most);
        } catch (IOException e) {
            return feed("https://www.bing.com/news/search?q=" + enc("\"" + share + "\" bourse") + "&format=rss&setlang=fr&cc=FR", share, now, most);
        }
    }

    private static List<Feed.Item> feed(String url, String share, long now, int most) throws IOException {
        String xml = get(url);
        if (!Feed.isFeed(xml)) throw new IOException("not a feed");
        return Feed.read(xml, share, now, most);
    }

    private Net() {}
}
