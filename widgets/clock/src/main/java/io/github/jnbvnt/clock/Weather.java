package io.github.jnbvnt.clock;

import android.content.Context;
import java.io.IOException;
import org.json.JSONException;
import org.json.JSONObject;

/** Reads the weather again, then draws the widgets. Runs on a background thread. */
final class Weather {
    static void run(Context c) {
        JSONObject s = Store.read(c);
        boolean city = "city".equals(s.optString("mode"));
        double[] spot = city ? new double[] {s.optDouble("lat"), s.optDouble("lon")} : Where.last(c);
        // The position of the phone is the default. The city of the user, or the last known place, is the backup.
        if (spot == null && s.optDouble("lat") != 0 && s.optDouble("lon") != 0) spot = new double[] {s.optDouble("lat"), s.optDouble("lon")};
        double[] where = spot;
        Store.edit(c, now -> {
            if (where == null) { now.put("failed", true); return; }
            try {
                Net.Now got = Net.now(where[0], where[1]);
                now.put("lat", where[0]).put("lon", where[1]).put("temp", got.temp).put("code", got.code)
                    .put("day", got.day).put("hi", got.hi).put("lo", got.lo).put("at", System.currentTimeMillis()).put("failed", false);
                if (!city) {
                    String place = Where.name(c, where[0], where[1]);
                    if (!place.isEmpty()) now.put("place", place);
                }
            } catch (IOException | JSONException e) { now.put("failed", true); }
        });
        Clock.drawAll(c);
    }

    /** The French name of a weather code of Open-Meteo. */
    static String label(int code) {
        if (code == 0) return "Ciel dégagé";
        if (code <= 2) return "Peu nuageux";
        if (code == 3) return "Couvert";
        if (code <= 48) return "Brouillard";
        if (code < 58) return "Bruine";
        if (code < 70) return "Pluie";
        if (code < 80) return "Neige";
        if (code < 85) return "Averses";
        if (code < 95) return "Neige";
        return "Orage";
    }

    /** The icon: the day and the night do not show the same sun. */
    static int icon(int code, boolean day) {
        if (code == 0) return day ? R.drawable.clock_sun : R.drawable.clock_moon;
        if (code <= 2) return day ? R.drawable.clock_partly : R.drawable.clock_night;
        if (code == 3) return R.drawable.clock_cloud;
        if (code <= 48) return R.drawable.clock_fog;
        if (code < 58) return R.drawable.clock_drizzle;
        if (code < 80) return code < 70 ? R.drawable.clock_rain : R.drawable.clock_snow;
        if (code < 85) return R.drawable.clock_rain;
        if (code < 95) return R.drawable.clock_snow;
        return R.drawable.clock_storm;
    }

    private Weather() {}
}
