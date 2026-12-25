package io.github.jnbvnt.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Asks for the color of one widget: the system color, a color of the palette, or any color
 * with sliders. The picker reports Ink.SYSTEM when the user goes back to the system color.
 */
public final class ColorPicker {
    /** Receives the color that the user chose. Ink.SYSTEM: the widget follows the system. */
    public interface Pick { void chosen(int color); }

    /** Colors that stay readable on a light or a dark background. */
    static final int[] PALETTE = {
        0xFFD71920, 0xFFE8752A, 0xFF9C7A00, 0xFF1E9E5A,
        0xFF2E86C9, 0xFF7A5AF8, 0xFFC93BA8, 0xFF6B6B6B,
    };

    private static final int MIN_LIGHT = 15;   // a color that is too clear is not readable

    public static void show(Activity a, int current, Pick pick) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(a, 20);
        box.setPadding(pad, pad, pad, pad);
        AlertDialog[] held = new AlertDialog[1];
        held[0] = new AlertDialog.Builder(a).setTitle("Couleur du widget").setView(box).create();

        box.addView(choice(a, "Couleur du système", v -> { held[0].dismiss(); pick.chosen(Ink.SYSTEM); }));
        for (int k = 0; k < PALETTE.length; k += 4) {
            LinearLayout line = new LinearLayout(a);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < 4; i++) {
                int color = PALETTE[k + i];
                View dot = new View(a);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(a, 44), 1);
                p.setMargins(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
                dot.setLayoutParams(p);
                GradientDrawable d = new GradientDrawable();
                d.setShape(GradientDrawable.OVAL);
                d.setColor(color);
                dot.setBackground(d);
                dot.setContentDescription(String.format("#%06X", color & 0xFFFFFF));
                dot.setOnClickListener(v -> { held[0].dismiss(); pick.chosen(color); });
                line.addView(dot);
            }
            box.addView(line);
        }
        box.addView(choice(a, "Autre couleur…", v -> free(a, current, pick)));
        held[0].show();
    }

    private static TextView choice(Activity a, String text, View.OnClickListener click) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(15);
        t.setPadding(0, dp(a, 12), 0, dp(a, 12));
        t.setOnClickListener(click);
        return t;
    }

    /** The free picker: one slider for the hue, one for the saturation, one for the light. */
    private static void free(Activity a, int current, Pick pick) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(a, 20);
        box.setPadding(pad, pad, pad, pad);

        View seen = new View(a);
        seen.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(a, 44)));
        box.addView(seen);

        SeekBar[] bars = new SeekBar[3];
        int[] most = {360, 100, 100};
        float[] start = new float[3];
        if (current != Ink.SYSTEM) android.graphics.Color.colorToHSV(current, start);
        else { start[0] = 210; start[1] = 0.8f; start[2] = 0.6f; }
        for (int k = 0; k < 3; k++) {
            box.addView(word(a, new String[] {"TEINTE", "SATURATION", "LUMINOSITÉ"}[k]));
            SeekBar bar = new SeekBar(a);
            bar.setMax(most[k]);
            bar.setProgress(k == 0 ? (int) start[0] : Math.round(start[k] * most[k]));
            bars[k] = bar;
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int v, boolean from) { paint(seen, bars); }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
            box.addView(bar);
        }
        paint(seen, bars);
        new AlertDialog.Builder(a).setTitle("Couleur libre").setView(box)
            .setPositiveButton("OK", (d, w) -> pick.chosen(paint(seen, bars)))
            .setNegativeButton("Annuler", null).show();
    }

    private static TextView word(Activity a, String text) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(12);
        return t;
    }

    private static int paint(View seen, SeekBar[] bars) {
        int color = rgb(bars[0].getProgress(), bars[1].getProgress() / 100f, Math.max(bars[2].getProgress(), MIN_LIGHT) / 100f);
        seen.setBackgroundColor(color);
        return color;
    }

    static int dp(Activity a, int v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    /** Hue, saturation and light to RGB, in pure Java, so that the tests can check it. */
    static int rgb(float h, float s, float v) {
        h = ((h % 360) + 360) % 360 / 60f;
        float f = h - (int) h, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        int i = (int) h;
        if (i == 0) { r = v; g = t; b = p; }
        else if (i == 1) { r = q; g = v; b = p; }
        else if (i == 2) { r = p; g = v; b = t; }
        else if (i == 3) { r = p; g = q; b = v; }
        else if (i == 4) { r = t; g = p; b = v; }
        else { r = v; g = p; b = q; }
        return 0xFF000000 | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    private ColorPicker() {}
}
