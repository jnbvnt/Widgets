package io.github.jnbvnt.clock;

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
import android.widget.Switch;
import android.widget.LinearLayout;
import android.widget.TextView;
import io.github.jnbvnt.ui.ColorPicker;
import io.github.jnbvnt.ui.Ink;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

/** The settings of the clock: the place of the weather, and the color of each instance on the home screen. */
public final class ClockActivity extends Activity {
    private static final int ASK = 1;
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();

    private LinearLayout places, colors;
    private TextView status;
    private EditText city;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        // A launcher that opens this screen while it adds a widget must not cancel the widget
        int widget = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widget != AppWidgetManager.INVALID_APPWIDGET_ID) setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget));
        setContentView(R.layout.clock_main);
        places = findViewById(R.id.clock_places);
        colors = findViewById(R.id.clock_colors);
        status = findViewById(R.id.clock_status);
        city = findViewById(R.id.clock_in_city);
        findViewById(R.id.clock_gps).setOnClickListener(v -> ask());
        city.setOnEditorActionListener((v, id, e) -> { if (id == EditorInfo.IME_ACTION_SEARCH) { search(); return true; } return false; });
        ((Switch) findViewById(R.id.clock_switch)).setOnCheckedChangeListener((sw, on) -> {
            Store.edit(this, s -> s.put("clear", on));
            Clock.drawAll(this);
        });
        WeatherJob.plan(this);
    }

    @Override protected void onResume() { super.onResume(); show(); }

    /** The state of the position, the last weather, and one row for each instance of the widget. */
    private void show() {
        JSONObject s = Store.read(this);
        ((TextView) findViewById(R.id.clock_gps)).setText("Position du téléphone" + (Where.allowed(this) ? " · activée" : " · permission refusée"));
        ((Switch) findViewById(R.id.clock_switch)).setChecked(s.optBoolean("clear"));
        boolean ok = !s.optBoolean("failed") && s.has("temp");
        status.setText(ok
            ? Clock.temp(s.optDouble("temp")) + " · " + Weather.label(s.optInt("code")) + (s.optString("place").isEmpty() ? "" : " · " + s.optString("place"))
            : s.optBoolean("failed") ? "Météo : pas de réseau." : "Météo à venir.");
        colors.removeAllViews();
        findViewById(R.id.clock_hint).setVisibility(View.GONE);
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        for (int id : m.getAppWidgetIds(new ComponentName(this, ClockWidget.class))) {
            View row = getLayoutInflater().inflate(R.layout.clock_row_color, colors, false);
            int chosen = Ink.read(this, id);
            ((TextView) row.findViewById(R.id.clock_color_name)).setText(getString(R.string.clock_name));
            ((TextView) row.findViewById(R.id.clock_color_state)).setText(chosen == Ink.SYSTEM ? "Système" : String.format("#%06X", chosen & 0xFFFFFF));
            paint(row.findViewById(R.id.clock_color_dot), chosen);
            row.setOnClickListener(v -> ColorPicker.show(this, Ink.read(this, id), color -> {
                Ink.write(this, id, color);
                Clock.drawAll(this);
                show();
            }));
            colors.addView(row);
        }
    }

    private void paint(View dot, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        if (color == Ink.SYSTEM) {
            d.setColor(getColor(R.color.ground));
            d.setStroke(Math.round(2 * getResources().getDisplayMetrics().density), getColor(R.color.line));
        } else d.setColor(color);
        dot.setBackground(d);
    }

    // ---- The place

    private void ask() {
        if (Where.allowed(this)) {
            Store.edit(this, s -> s.put("mode", "gps"));
            changed();
        } else requestPermissions(new String[] {android.Manifest.permission.ACCESS_COARSE_LOCATION, android.Manifest.permission.ACCESS_FINE_LOCATION}, ASK);
    }

    @Override public void onRequestPermissionsResult(int ask, String[] permissions, int[] granted) {
        if (ask != ASK) return;
        if (Where.allowed(this)) {
            Store.edit(this, s -> s.put("mode", "gps"));
            changed();
        } else status.setText("Permission refusée : écris ta ville à la place.");
    }

    private void search() {
        String q = city.getText().toString().trim();
        if (q.isEmpty()) return;
        status.setText("Recherche…");
        WORK.execute(() -> {
            List<Net.Place> found;
            try { found = Net.find(q); } catch (IOException e) { found = null; }
            List<Net.Place> hit = found;
            runOnUiThread(() -> {
                if (hit == null) { status.setText("Pas de réseau."); return; }
                if (hit.isEmpty()) { status.setText("Ville introuvable."); return; }
                places.removeAllViews();
                for (Net.Place p : hit) {
                    View row = getLayoutInflater().inflate(R.layout.clock_row_place, places, false);
                    ((TextView) row.findViewById(R.id.clock_place_name)).setText(p.name);
                    ((TextView) row.findViewById(R.id.clock_place_meta)).setText((p.area.isEmpty() ? "" : p.area + " · ") + p.country);
                    row.setOnClickListener(v -> pick(p));
                    places.addView(row);
                }
                status.setText("Choisis ta ville.");
            });
        });
    }

    private void pick(Net.Place p) {
        Store.edit(this, s -> s.put("mode", "city").put("place", p.name).put("lat", p.lat).put("lon", p.lon));
        places.removeAllViews();
        city.setText("");
        status.setText("Ville : " + p.name);
        changed();
    }

    private void changed() {
        show();
        Clock.drawAll(this);
        WeatherJob.now(this);
    }
}
