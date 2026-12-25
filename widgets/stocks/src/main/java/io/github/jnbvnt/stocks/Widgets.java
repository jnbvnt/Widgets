package io.github.jnbvnt.stocks;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import io.github.jnbvnt.ui.Ink;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Draws the two widgets, each instance with the color that the user chose. */
final class Widgets {
    static final String UNIT = "io.github.jnbvnt.stocks.UNIT", REFRESH = "io.github.jnbvnt.stocks.REFRESH",
        FILTER = "io.github.jnbvnt.stocks.FILTER", CHOOSE = "io.github.jnbvnt.stocks.CHOOSE";

    private static final String ALL = "Toutes";

    private static final class Row { JSONObject i; boolean ok; double pct, cost, value, was; }

    static void drawAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        JSONObject s = Store.read(c);
        // Each instance can have its own color, so the drawing is per instance
        for (int id : m.getAppWidgetIds(new ComponentName(c, PortfolioWidget.class))) m.updateAppWidget(id, portfolio(c, s, Ink.read(c, id)));
        for (int id : m.getAppWidgetIds(new ComponentName(c, NewsWidget.class))) m.updateAppWidget(id, news(c, s, Ink.read(c, id)));
    }

    // ---- Portfolio

    private static RemoteViews portfolio(Context c, JSONObject s, int user) {
        List<Row> rows = new ArrayList<>();
        JSONArray items = s.optJSONArray("items");
        JSONObject fx = s.optJSONObject("fx");
        for (int k = 0; k < items.length(); k++) {
            Row r = new Row();
            r.i = items.optJSONObject(k);
            String cur = r.i.optString("cur", "EUR");
            double price = r.i.optDouble("price", 0), pru = r.i.optDouble("pru", 0), n = r.i.optDouble("n", 0), rate = cur.equals("EUR") ? 1 : fx.optDouble(cur, 0);
            r.ok = price > 0 && rate > 0 && pru > 0;
            if (r.ok) {
                r.pct = (price / pru - 1) * 100;
                r.cost = n * pru * rate;
                r.value = n * price * rate;
                r.was = n * r.i.optDouble("prev", price) * rate;
            }
            rows.add(r);
        }
        rows.sort((x, y) -> Double.compare(y.value, x.value));
        return new RemoteViews(Map.of(
            new SizeF(110, 100), portfolio(c, s, rows, R.layout.stocks_portfolio_small, true, user),
            new SizeF(250, 100), portfolio(c, s, rows, R.layout.stocks_portfolio_wide, false, user),
            new SizeF(250, 270), portfolio(c, s, rows, R.layout.stocks_portfolio_large, false, user)));
    }

    private static RemoteViews portfolio(Context c, JSONObject s, List<Row> rows, int layout, boolean small, int user) {
        RemoteViews v = new RemoteViews(c.getPackageName(), layout);
        int view = s.optInt("view");   // 0: percent, 1: euros, 2: price
        boolean large = layout == R.layout.stocks_portfolio_large;
        double cost = 0, value = 0, was = 0;
        for (Row r : rows) { cost += r.cost; value += r.value; was += r.was; }
        boolean ready = cost > 0;
        double gain = value - cost, pct = ready ? (value / cost - 1) * 100 : 0;

        String big = ready ? (view == 1 ? Fmt.gain(gain) : Fmt.pct(pct)) : rows.isEmpty() ? Fmt.money(0, "EUR", false) : "En attente";
        Bitmap dots = Led.draw(big);
        v.setViewVisibility(R.id.hero, dots != null ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.hero_text, dots != null ? View.GONE : View.VISIBLE);
        int color = ready ? tone(pct) : R.color.ink;
        if (dots != null) {
            v.setImageViewBitmap(R.id.hero, dots);
            if (user == Ink.SYSTEM) v.setColor(R.id.hero, "setColorFilter", color);
            else v.setInt(R.id.hero, "setColorFilter", user);   // the color of the user replaces the green and the red
            v.setContentDescription(R.id.hero, big);
        } else {
            if (user == Ink.SYSTEM) v.setColor(R.id.hero_text, "setTextColor", color);
            else v.setTextColor(R.id.hero_text, user);
        }
        String age = "";
        long hours = (System.currentTimeMillis() - s.optLong("at")) / 3600000L;
        if (ready && hours >= 2 && large) age = hours < 48 ? " · il y a " + hours + " h" : " · il y a " + hours / 24 + " j";   // old prices show their age
        v.setTextViewText(R.id.fact, ready ? (view == 1 ? Fmt.pct(pct) : Fmt.gain(gain)) + age : rows.isEmpty() ? "Aucune action" : s.optBoolean("failed") ? "Pas de cours" : "Cours à venir");
        v.setColor(R.id.fact, "setTextColor", ready ? tone(pct) : R.color.soft);
        v.setViewVisibility(R.id.swap, ready ? View.VISIBLE : View.GONE);
        v.setTextViewText(R.id.title, view == 2 && ready ? (large ? "COURS ACTUELS" : "COURS") : large ? "MES ACTIONS" : "ACTIONS");
        if (user != Ink.SYSTEM) v.setTextColor(R.id.title, user);
        v.setOnClickPendingIntent(R.id.swap, tell(c, PortfolioWidget.class, UNIT));
        v.setOnClickPendingIntent(R.id.refresh, tell(c, PortfolioWidget.class, REFRESH));
        v.setOnClickPendingIntent(R.id.add, screen(c));
        Ink.tint(v, R.id.swap, user, R.color.ink);
        Ink.tint(v, R.id.refresh, user, R.color.ink);
        Ink.tint(v, R.id.add, user, R.color.ink);

        v.setViewVisibility(R.id.empty, rows.isEmpty() ? View.VISIBLE : View.GONE);
        v.setTextViewText(R.id.empty, "Touche + pour saisir tes actions");
        if (large) {
            v.setViewVisibility(R.id.totals, ready ? View.VISIBLE : View.GONE);
            double day = was > 0 ? (value / was - 1) * 100 : 0;
            v.setTextViewText(R.id.cost, Fmt.money(cost, "EUR", false));
            v.setTextViewText(R.id.value, Fmt.money(value, "EUR", false));
            v.setTextViewText(R.id.day, view == 1 ? Fmt.gain(value - was) : Fmt.pct(day));
            v.setColor(R.id.day, "setTextColor", tone(day));
        }

        RemoteViews.RemoteCollectionItems.Builder list = new RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1);
        for (Row r : rows) list.addItem(r.i.optLong("id"), share(c, r, view, small, large));
        v.setRemoteAdapter(R.id.list, list.build());
        v.setPendingIntentTemplate(R.id.list, open(c));
        return v;
    }

    private static RemoteViews share(Context c, Row r, int view, boolean small, boolean large) {
        RemoteViews v = new RemoteViews(c.getPackageName(), small ? R.layout.stocks_row_share_small : R.layout.stocks_row_share);
        String cur = r.i.optString("cur", "EUR"), sym = r.i.optString("sym"), price = Fmt.price(r.i.optDouble("price", 0), cur);
        double pru = r.i.optDouble("pru", 0);
        v.setTextViewText(R.id.name, Store.label(r.i));
        v.setTextViewText(R.id.mark, !r.ok ? (r.i.optBoolean("lost") ? "Inconnue" : "Attente") : view == 2 ? price : view == 1 ? Fmt.gain(r.value - r.cost) : Fmt.pct(r.pct));
        v.setColor(R.id.mark, "setTextColor", !r.ok ? R.color.soft : view == 2 ? R.color.ink : tone(r.pct));
        String other = !r.ok ? "" : small ? (view == 2 ? Fmt.pct(r.pct) : price) : large ? (view == 0 ? Fmt.gain(r.value - r.cost) : Fmt.pct(r.pct)) : "";
        v.setTextViewText(R.id.aside, other);
        if (!small) {
            String path = Fmt.price(pru, cur) + (r.ok ? " → " + price : "");
            v.setTextViewText(R.id.meta, large ? Fmt.num(r.i.optDouble("n", 0), 0, 4) + " × " + path : path);
        }
        v.setOnClickFillInIntent(R.id.row, new Intent().putExtra("url", sym.isEmpty() ? "" : "https://finance.yahoo.com/quote/" + Net.enc(sym)));
        return v;
    }

    private static int tone(double pct) {
        double r = Math.round(pct * 10) / 10.0;
        return r > 0 ? R.color.up : r < 0 ? R.color.down : R.color.soft;
    }

    // ---- News

    private static RemoteViews news(Context c, JSONObject s, int user) {
        return new RemoteViews(Map.of(new SizeF(110, 100), news(c, s, user, false), new SizeF(250, 100), news(c, s, user, true)));
    }

    /** The title is the filter: it names the share that shows, and a tap opens the list of shares. */
    private static RemoteViews news(Context c, JSONObject s, int user, boolean wide) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.stocks_news);
        List<String> shares = Store.newsShares(s);
        String only = Store.newsOnly(s);
        boolean market = shares.isEmpty(), open = !market && s.optBoolean("newsOpen");
        v.setTextViewText(R.id.title, market ? Store.MARKET : only.isEmpty() ? ALL : only);
        v.setTextViewCompoundDrawablesRelative(R.id.title, 0, 0, market ? 0 : open ? R.drawable.caret_up : R.drawable.caret_down, 0);
        v.setContentDescription(R.id.title, market ? Store.MARKET : (only.isEmpty() ? ALL : only) + (open ? ", fermer la liste" : ", choisir une action"));
        if (!market) v.setOnClickPendingIntent(R.id.title, tell(c, NewsWidget.class, FILTER));
        if (user != Ink.SYSTEM) v.setTextColor(R.id.title, user);
        v.setViewVisibility(R.id.refresh, wide ? View.VISIBLE : View.GONE);
        v.setOnClickPendingIntent(R.id.refresh, tell(c, NewsWidget.class, REFRESH));
        v.setOnClickPendingIntent(R.id.add, screen(c));
        Ink.tint(v, R.id.refresh, user, R.color.ink);
        Ink.tint(v, R.id.add, user, R.color.ink);

        List<JSONObject> all = new ArrayList<>();
        JSONArray saved = s.optJSONArray("news");
        for (int k = 0; k < saved.length(); k++) if (only.isEmpty() || only.equals(saved.optJSONObject(k).optString("share"))) all.add(saved.optJSONObject(k));
        if (!only.isEmpty()) all.sort((x, y) -> Long.compare(y.optLong("at"), x.optLong("at")));   // one share: the newest first

        RemoteViews.RemoteCollectionItems.Builder list = new RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(3);
        if (open) {
            list.addItem(0, choice(c, "", only, saved.length(), wide));
            for (int k = 0; k < shares.size(); k++) {
                int n = 0;
                for (int i = 0; i < saved.length(); i++) if (shares.get(k).equals(saved.optJSONObject(i).optString("share"))) n++;
                list.addItem(k + 1, choice(c, shares.get(k), only, n, wide));
            }
        } else {
            // A widget message has a size limit, so the list stops at 25 rows
            for (int k = 0; k < Math.min(25, all.size()); k++) list.addItem(k, article(c, all.get(k), market || !only.isEmpty(), wide));
        }
        v.setRemoteAdapter(R.id.list, list.build());
        v.setPendingIntentTemplate(R.id.list, open ? choose(c) : open(c));
        v.setViewVisibility(R.id.empty, !open && all.isEmpty() ? View.VISIBLE : View.GONE);
        v.setTextViewText(R.id.empty, s.optBoolean("newsFailed") ? "Pas de réseau" : s.has("newsAt") ? "Rien de neuf cette semaine" : "Chargement");
        return v;
    }

    /** For one share, the headline is the main text, because the title of the widget gives the name. */
    private static RemoteViews article(Context c, JSONObject i, boolean one, boolean wide) {
        RemoteViews r = new RemoteViews(c.getPackageName(), one ? R.layout.stocks_row_headline : R.layout.stocks_row_news);
        StringBuilder meta = new StringBuilder();
        for (String part : new String[] {wide ? i.optString("kind") : "", one ? i.optString("source") : ""}) if (!part.isEmpty()) meta.append(part).append(" · ");
        if (!one) r.setTextViewText(R.id.name, i.optString("share"));
        r.setTextViewText(R.id.meta, meta.append(age(i.optLong("at"))));
        r.setTextViewText(R.id.text, i.optString("title"));
        r.setOnClickFillInIntent(R.id.row, new Intent().putExtra("url", i.optString("url")));
        return r;
    }

    private static RemoteViews choice(Context c, String share, String only, int count, boolean wide) {
        RemoteViews r = new RemoteViews(c.getPackageName(), R.layout.stocks_row_choice);
        r.setTextViewText(R.id.name, share.isEmpty() ? ALL : share);
        r.setViewVisibility(R.id.mark, share.equals(only) ? View.VISIBLE : View.GONE);
        r.setTextViewText(R.id.aside, wide ? String.valueOf(count) : "");
        r.setOnClickFillInIntent(R.id.row, new Intent().putExtra("share", share));
        return r;
    }

    private static String age(long at) {
        long m = Math.max(1, (System.currentTimeMillis() - at) / 60000);
        return m < 60 ? m + " min" : m < 1440 ? Math.round(m / 60.0) + " h" : Math.round(m / 1440.0) + " j";
    }

    // ---- What a tap does

    private static PendingIntent tell(Context c, Class<?> widget, String what) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, widget).setAction(what), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent screen(Context c) {
        return PendingIntent.getActivity(c, 0, new Intent(c, StocksActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Mutable, because each row of the list adds its address. */
    private static PendingIntent open(Context c) {
        return PendingIntent.getActivity(c, 1, new Intent(c, OpenActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent choose(Context c) {
        return PendingIntent.getBroadcast(c, 2, new Intent(c, NewsWidget.class).setAction(CHOOSE), PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private Widgets() {}
}
