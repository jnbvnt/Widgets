package io.github.jnbvnt.clock;

import android.content.Context;
import org.json.JSONException;
import org.json.JSONObject;

/** The state of the clock widget: the place and the last weather, kept on the phone. */
final class Store {
    interface Edit { void on(JSONObject s) throws JSONException; }
    private static final Object LOCK = new Object();

    static JSONObject read(Context c) {
        synchronized (LOCK) {
            JSONObject s;
            try { s = new JSONObject(c.getSharedPreferences("clock", 0).getString("s", "{}")); } catch (JSONException e) { s = new JSONObject(); }
            try {
                if (!s.has("mode")) s.put("mode", "gps");   // the position of the phone by default, or a city
                if (!s.has("place")) s.put("place", "");
                if (!s.has("lat")) s.put("lat", 0.0);
                if (!s.has("lon")) s.put("lon", 0.0);
            } catch (JSONException e) { throw new IllegalStateException(e); }
            return s;
        }
    }

    /** Reads, changes and writes in one step. */
    static void edit(Context c, Edit change) {
        synchronized (LOCK) {
            JSONObject s = read(c);
            try { change.on(s); } catch (JSONException e) { return; }
            c.getSharedPreferences("clock", 0).edit().putString("s", s.toString()).commit();
        }
    }

    private Store() {}
}
