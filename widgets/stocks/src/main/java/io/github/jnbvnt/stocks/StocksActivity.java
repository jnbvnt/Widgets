package io.github.jnbvnt.stocks;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import io.github.jnbvnt.ui.ColorPicker;
import io.github.jnbvnt.ui.Ink;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The list of shares: add, correct, remove. And the color of each widget on the home screen. */
public final class StocksActivity extends Activity {
    private static final int MOST = 40;
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private EditText name, count, pru;
    private TextView save, status, undo;
    private LinearLayout shares, colors;
    private long editing = -1;   // the share being corrected
    private JSONObject gone;     // the last share removed

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        // A launcher that opens this screen while it adds a widget must not cancel the widget
        int widget = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widget != AppWidgetManager.INVALID_APPWIDGET_ID) setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget));
        setContentView(R.layout.stocks_main);
        name = findViewById(R.id.in_name);
        count = findViewById(R.id.in_count);
        pru = findViewById(R.id.in_pru);
        save = findViewById(R.id.save);
        status = findViewById(R.id.status);
        undo = findViewById(R.id.undo);
        shares = findViewById(R.id.shares);
        colors = findViewById(R.id.colors);
        save.setOnClickListener(v -> save());
        undo.setOnClickListener(v -> undo());
        pru.setOnEditorActionListener((v, id, e) -> { if (id == EditorInfo.IME_ACTION_DONE) { save(); return true; } return false; });
        RefreshJob.plan(this);
    }

    @Override protected void onResume() { super.onResume(); show(); colors(); }

    private void save() {
        String q = name.getText().toString().trim();
        double n = Fmt.parse(count.getText().toString()), p = Fmt.parse(pru.getText().toString());
        if (q.isEmpty() || !(n > 0) || !(p > 0)) { status.setText("Il faut un nom, un nombre et un PRU."); return; }
        long id = editing;
        save.setEnabled(false);
        status.setText("Recherche…");
        WORK.execute(() -> {
            String[] hit = null;
            boolean offline = false, known = false;
            if (id >= 0) {
                JSONArray items = Store.read(this).optJSONArray("items");
                int at = Store.indexOf(items, id);
                known = at >= 0 && items.optJSONObject(at).optString("q").equals(q) && !items.optJSONObject(at).optString("sym").isEmpty();
            }
            if (!known) try { hit = Net.find(q); } catch (IOException e) { offline = true; }   // offline: the search runs later
            if (!known && hit == null && !offline) { say("Action introuvable : essaie son code ou son ISIN.", false); return; }
            String[] found = hit;
            boolean keep = known;
            boolean[] full = {false};
            Store.edit(this, s -> {
                JSONArray items = s.getJSONArray("items");
                int at = id >= 0 ? Store.indexOf(items, id) : -1;
                for (int i = 0; at < 0 && i < items.length(); i++) {
                    JSONObject x = items.getJSONObject(i);
                    if (x.optString("q").equalsIgnoreCase(q) || (found != null && found[0].equals(x.optString("sym")))) at = i;   // already in the list: correct it
                }
                if (at < 0 && items.length() >= MOST) { full[0] = true; return; }
                JSONObject x = at >= 0 ? items.getJSONObject(at) : new JSONObject().put("id", s.optLong("next", 1));
                if (at < 0) { s.put("next", s.optLong("next", 1) + 1); items.put(x); }
                if (!keep) {
                    for (String k : new String[] {"sym", "name", "price", "prev", "cur", "lost"}) x.remove(k);
                    if (found != null) x.put("sym", found[0]).put("name", found[1]);
                }
                x.put("q", q).put("n", n).put("pru", p);
                s.put("newsAt", 0);
            });
            if (full[0]) { say("Liste complète : " + MOST + " actions.", false); return; }
            say(offline ? "Enregistré. Le cours viendra avec le réseau." : found != null ? "Enregistré : " + found[0] + ", " + found[1] : "Enregistré.", true);
            Refresher.run(getApplicationContext(), true);
            runOnUiThread(this::show);
        });
    }

    private void say(String text, boolean done) {
        runOnUiThread(() -> {
            save.setEnabled(true);
            status.setText(text);
            if (!done) return;
            editing = -1;
            gone = null;
            save.setText("AJOUTER");
            for (EditText t : new EditText[] {name, count, pru}) t.setText("");
            name.clearFocus();
            pru.clearFocus();
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(name.getWindowToken(), 0);
            show();
        });
    }

    private void show() {
        undo.setVisibility(gone == null ? View.GONE : View.VISIBLE);
        shares.removeAllViews();
        JSONArray items = Store.read(this).optJSONArray("items");
        for (int k = 0; k < items.length(); k++) {
            JSONObject i = items.optJSONObject(k);
            View row = getLayoutInflater().inflate(R.layout.stocks_row_edit, shares, false);
            String cur = i.optString("cur", "EUR"), sym = i.optString("sym"), label = Store.label(i);
            ((TextView) row.findViewById(R.id.name)).setText(label);
            ((TextView) row.findViewById(R.id.meta)).setText(Fmt.num(i.optDouble("n", 0), 0, 4) + " × " + Fmt.price(i.optDouble("pru", 0), cur) + (sym.isEmpty() ? "" : " · " + sym));
            row.findViewById(R.id.edit).setOnClickListener(v -> correct(i));
            View x = row.findViewById(R.id.remove);
            x.setContentDescription("Retirer " + label);
            x.setOnClickListener(v -> remove(i));
            shares.addView(row);
        }
    }

    // ---- The colors of the widgets

    /** One row for each instance on the home screen: the user chooses its color. */
    private void colors() {
        colors.removeAllViews();
        findViewById(R.id.colors_hint).setVisibility(View.GONE);
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        rows(colors, m, PortfolioWidget.class, getString(R.string.stocks_portfolio_name));
        rows(colors, m, NewsWidget.class, getString(R.string.stocks_news_name));
    }

    private void rows(LinearLayout box, AppWidgetManager m, Class<?> widget, String name) {
        for (int id : m.getAppWidgetIds(new ComponentName(this, widget))) {
            View row = getLayoutInflater().inflate(R.layout.stocks_row_color, box, false);
            int chosen = Ink.read(this, id);
            ((TextView) row.findViewById(R.id.name)).setText(name);
            ((TextView) row.findViewById(R.id.state)).setText(chosen == Ink.SYSTEM ? "Système" : String.format("#%06X", chosen & 0xFFFFFF));
            paint(row.findViewById(R.id.dot), chosen);
            row.setOnClickListener(v -> ColorPicker.show(this, Ink.read(this, id), color -> {
                Ink.write(this, id, color);
                Widgets.drawAll(this);
                colors();
            }));
            box.addView(row);
        }
    }

    /** An empty circle for the system color, a full circle for the color of the user. */
    private void paint(View dot, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        if (color == Ink.SYSTEM) {
            d.setColor(getColor(R.color.ground));
            d.setStroke(Math.round(2 * getResources().getDisplayMetrics().density), getColor(R.color.line));
        } else d.setColor(color);
        dot.setBackground(d);
    }

    private void correct(JSONObject i) {
        editing = i.optLong("id");
        name.setText(i.optString("q"));
        count.setText(java.math.BigDecimal.valueOf(i.optDouble("n", 0)).stripTrailingZeros().toPlainString());
        pru.setText(java.math.BigDecimal.valueOf(i.optDouble("pru", 0)).stripTrailingZeros().toPlainString());
        save.setText("ENREGISTRER");
        status.setText("Correction de " + Store.label(i));
    }

    private void remove(JSONObject i) {
        long id = i.optLong("id");
        Store.edit(this, s -> {
            int at = Store.indexOf(s.getJSONArray("items"), id);
            if (at >= 0) s.getJSONArray("items").remove(at);
            dropNews(s, Store.label(i));
        });
        if (editing == id) { editing = -1; save.setText("AJOUTER"); }
        gone = i;
        status.setText(Store.label(i) + " retirée");
        changed();
    }

    private static void dropNews(JSONObject s, String share) throws JSONException {
        JSONArray old = s.getJSONArray("news"), kept = new JSONArray();
        for (int k = 0; k < old.length(); k++) if (!share.startsWith(old.getJSONObject(k).optString("share"))) kept.put(old.get(k));
        s.put("news", kept).put("newsAt", 0);
    }

    private void undo() {
        JSONObject back = gone;
        if (back == null) return;
        gone = null;
        Store.edit(this, s -> { s.getJSONArray("items").put(back); s.put("newsAt", 0); });
        status.setText(Store.label(back) + " remise");
        changed();
    }

    private void changed() {
        show();
        Widgets.drawAll(this);
        RefreshJob.now(this, true);
    }
}
