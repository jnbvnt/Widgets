package io.github.jnbvnt.stocks;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The app state: one JSON object, kept on the phone, read by the screen and the two widgets. */
final class Store {
    interface Edit { void on(JSONObject s) throws JSONException; }

    static final String MARKET = "CAC 40";   // the news subject when the list is empty
    private static final Object LOCK = new Object();

    static JSONObject read(Context c) {
        synchronized (LOCK) {
            JSONObject s;
            try { s = new JSONObject(c.getSharedPreferences("etat", 0).getString("s", "{}")); } catch (JSONException e) { s = new JSONObject(); }
            try {
                if (!s.has("items")) s.put("items", new JSONArray());
                if (!s.has("news")) s.put("news", new JSONArray());
                if (!s.has("fx")) s.put("fx", new JSONObject());
            } catch (JSONException e) { throw new IllegalStateException(e); }
            return s;
        }
    }

    /** Reads, changes and writes in one step. Thus a price refresh never erases an entry made at the same time. */
    static void edit(Context c, Edit change) {
        synchronized (LOCK) {
            JSONObject s = read(c);
            try { change.on(s); } catch (JSONException e) { return; }
            c.getSharedPreferences("etat", 0).edit().putString("s", s.toString()).commit();
        }
    }

    static int indexOf(JSONArray items, long id) {
        for (int i = 0; i < items.length(); i++) if (items.optJSONObject(i).optLong("id") == id) return i;
        return -1;
    }

    /** The name as typed. For a ticker or an ISIN, the name from the exchange. */
    static String label(JSONObject i) {
        String q = i.optString("q"), name = i.optString("name"), sym = i.optString("sym");
        if (name.isEmpty() || sym.isEmpty()) return q;
        boolean code = q.matches("(?i)[A-Z]{2}[A-Z0-9]{9}\\d") || sym.split("\\.")[0].equalsIgnoreCase(q.split("\\.")[0]);
        if (!code) return q;
        if (!name.equals(name.toUpperCase())) return name;
        StringBuilder b = new StringBuilder();
        boolean start = true;
        for (char ch : name.toLowerCase().toCharArray()) { b.append(start ? Character.toUpperCase(ch) : ch); start = ch == ' ' || ch == '-'; }
        return b.toString();
    }

    /** The names that the news search uses, in the order of the list. The company form (SA, SE, Inc) is removed. */
    static List<String> newsShares(JSONObject s) {
        List<String> out = new ArrayList<>();
        JSONArray items = s.optJSONArray("items");
        for (int i = 0; i < items.length(); i++) {
            String name = label(items.optJSONObject(i)).replaceFirst("(?i)\\s+(s\\.?a\\.?|se|n\\.?v\\.?|inc\\.?|corp\\.?|plc)$", "");
            if (!out.contains(name)) out.add(name);
        }
        return out;
    }

    /** The share that the news widget shows, or "" for all the shares. */
    static String newsOnly(JSONObject s) {
        String only = s.optString("newsOnly");
        return newsShares(s).contains(only) ? only : "";
    }

    private Store() {}
}
