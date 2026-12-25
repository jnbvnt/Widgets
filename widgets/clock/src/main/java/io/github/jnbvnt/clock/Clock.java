package io.github.jnbvnt.clock;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import io.github.jnbvnt.ui.Ink;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

/** Draws the clock: the time in dot-matrix signs, the date, and the weather, with the color of each instance. */
final class Clock {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE),
        DATE = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRANCE);

    static void drawAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, ClockWidget.class))) m.updateAppWidget(id, draw(c, id));
    }

    static RemoteViews draw(Context c, int id) {
        JSONObject s = Store.read(c);
        int user = Ink.read(c, id);
        LocalDateTime now = LocalDateTime.now();
        Bitmap time = Led.draw(now.format(TIME));
        boolean ok = !s.optBoolean("failed") && s.has("temp");
        Bitmap temp = ok ? Led.draw(temp(s.optDouble("temp"))) : null;
        return new RemoteViews(Map.of(
            new SizeF(110, 100), view(c, s, user, now, R.layout.clock_small, time, temp, ok),
            new SizeF(250, 100), view(c, s, user, now, R.layout.clock_wide, time, temp, ok),
            new SizeF(250, 270), view(c, s, user, now, R.layout.clock_large, time, temp, ok)));
    }

    private static RemoteViews view(Context c, JSONObject s, int user, LocalDateTime now, int layout, Bitmap time, Bitmap temp, boolean ok) {
        RemoteViews v = new RemoteViews(c.getPackageName(), layout);
        // The user can remove the background: the widget then merges with the wallpaper
        v.setInt(android.R.id.background, "setBackgroundResource", s.optBoolean("clear") ? 0 : R.drawable.bg);
        v.setImageViewBitmap(R.id.clock_time, time);
        Ink.tint(v, R.id.clock_time, user, R.color.ink);
        v.setContentDescription(R.id.clock_time, now.format(TIME));
        v.setTextViewText(R.id.clock_date, date(now.toLocalDate()));
        v.setTextViewText(R.id.clock_state, ok ? Weather.label(s.optInt("code")) : s.optBoolean("failed") ? "Pas de réseau" : "Météo à venir");
        v.setTextViewText(R.id.clock_place, s.optString("place"));
        v.setTextViewText(R.id.clock_range, ok ? "max " + temp(s.optDouble("hi")) + " · min " + temp(s.optDouble("lo")) : "");
        v.setViewVisibility(R.id.clock_icon, ok ? View.VISIBLE : View.INVISIBLE);
        v.setViewVisibility(R.id.clock_temp, ok ? View.VISIBLE : View.INVISIBLE);
        if (ok) {
            v.setImageViewResource(R.id.clock_icon, Weather.icon(s.optInt("code"), s.optBoolean("day", true)));
            Ink.tint(v, R.id.clock_icon, user, R.color.ink);
            v.setImageViewBitmap(R.id.clock_temp, temp);
            Ink.tint(v, R.id.clock_temp, user, R.color.ink);
        }
        if (user != Ink.SYSTEM) {   // the system colors of the layout stay, unless the user chose
            v.setTextColor(R.id.clock_date, user);
            v.setTextColor(R.id.clock_state, user);
            v.setTextColor(R.id.clock_place, user);
            v.setTextColor(R.id.clock_range, user);
        }
        return v;
    }

    /** "18°", or "−3°" under zero. The clock shows only whole numbers. */
    static String temp(double t) {
        long r = Math.round(t);
        return (r < 0 ? "\u2212" + -r : String.valueOf(r)) + "°";
    }

    /** "VEN. 25 DÉC." */
    static String date(LocalDate day) {
        return day.format(DATE).toUpperCase(Locale.FRANCE);
    }

    private Clock() {}
}
