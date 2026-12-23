package io.github.jnbvnt.stocks;

import android.content.Context;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Reads the prices and the news again, then draws the widgets. */
final class Refresher {
    private static final String BASE = "EUR";
    private static final Object ONE = new Object();   // one refresh at a time

    static void run(Context c, boolean news) {
        synchronized (ONE) {
            prices(c);
            Widgets.drawAll(c);
            if (news || System.currentTimeMillis() - Store.read(c).optLong("newsAt") > 55 * 60000L) { news(c); Widgets.drawAll(c); }
        }
    }

    private static void prices(Context c) {
        JSONObject s = Store.read(c);
        JSONArray items = s.optJSONArray("items");
        Map<Long, JSONObject> fresh = new HashMap<>();
        Map<String, Double> fx = new HashMap<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i), got = new JSONObject();
            String sym = item.optString("sym");
            try {
                if (sym.isEmpty()) {
                    String[] hit = Net.find(item.optString("q"));
                    got.put("lost", hit == null);
                    if (hit == null) { fresh.put(item.optLong("id"), got); continue; }
                    sym = hit[0];
                    got.put("sym", sym).put("name", hit[1]);
                }
                Net.Quote q = Net.quote(sym);
                got.put("price", q.price).put("prev", q.prev).put("cur", q.cur).put("lost", false);
                fresh.put(item.optLong("id"), got);
                if (!q.cur.equals(BASE) && !fx.containsKey(q.cur)) {
                    try { fx.put(q.cur, Net.quote(q.cur + BASE + "=X").price); } catch (IOException e) { /* keep the last rate */ }
                }
            } catch (IOException | JSONException e) { /* keep the last price */ }
        }
        boolean tried = items.length() > 0;
        Store.edit(c, now -> {
            JSONArray list = now.getJSONArray("items");
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.getJSONObject(i), got = fresh.get(item.optLong("id"));
                if (got == null) continue;
                for (java.util.Iterator<String> k = got.keys(); k.hasNext(); ) { String key = k.next(); item.put(key, got.get(key)); }
            }
            for (Map.Entry<String, Double> e : fx.entrySet()) now.getJSONObject("fx").put(e.getKey(), e.getValue());
            if (!fresh.isEmpty()) now.put("at", System.currentTimeMillis());
            now.put("failed", tried && fresh.isEmpty());
        });
    }

    private static void news(Context c) {
        JSONArray items = Store.read(c).optJSONArray("items");
        long now = System.currentTimeMillis();
        List<String> shares = new ArrayList<>();
        for (int i = 0; i < items.length() && shares.size() < 15; i++) {
            String name = Store.label(items.optJSONObject(i)).replaceFirst("(?i)\\s+(s\\.?a\\.?|se|n\\.?v\\.?|inc\\.?|corp\\.?|plc)$", "");
            if (!shares.contains(name)) shares.add(name);
        }
        if (shares.isEmpty()) shares.add("CAC 40");   // no shares yet: market news
        List<Feed.Item> all = new ArrayList<>();
        int good = 0;
        for (String share : shares) {
            try { all.addAll(Net.news(share, now)); good++; } catch (IOException e) { /* try again at the next refresh */ }
        }
        boolean ok = good > 0;
        all.sort((a, b) -> Double.compare(b.score, a.score));
        Store.edit(c, s -> {
            s.put("newsFailed", !ok);
            if (!ok) return;
            JSONArray out = new JSONArray();
            for (int i = 0; i < Math.min(25, all.size()); i++) {
                Feed.Item n = all.get(i);
                out.put(new JSONObject().put("share", n.share).put("title", n.title).put("source", n.source).put("url", n.url).put("kind", n.kind).put("at", n.at));
            }
            s.put("news", out).put("newsAt", now);
        });
    }

    private Refresher() {}
}
