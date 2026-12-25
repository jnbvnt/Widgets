package io.github.jnbvnt.clock;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The weather from Open-Meteo. No key, and the position is the only personal data that it sees. Do not call on the main thread. */
final class Net {
    private static final int MOST = 1_000_000;

    static final class Now { double temp, hi, lo; int code; boolean day; }
    static final class Place { String name, area, country; double lat, lon; }

    static String enc(String t) {
        try { return URLEncoder.encode(t, "UTF-8").replace("+", "%20"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }

    private static String get(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try {
            h.setConnectTimeout(12000);
            h.setReadTimeout(12000);
            h.setRequestProperty("User-Agent", "ClockWidget/1.0 (Android)");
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

    /** The weather of the moment, and the high and the low of the day. */
    static Now now(double lat, double lon) throws IOException {
        try {
            JSONObject r = new JSONObject(get("https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                + "&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto"));
            JSONObject cur = r.getJSONObject("current"), day = r.getJSONObject("daily");
            Now n = new Now();
            n.temp = cur.getDouble("temperature_2m");
            n.code = cur.getInt("weather_code");
            n.day = cur.optInt("is_day", 1) == 1;
            n.hi = day.getJSONArray("temperature_2m_max").getDouble(0);
            n.lo = day.getJSONArray("temperature_2m_min").getDouble(0);
            return n;
        } catch (JSONException e) { throw new IOException(e); }
    }

    /** The cities that match a name, for the settings screen. */
    static List<Place> find(String q) throws IOException {
        List<Place> out = new ArrayList<>();
        try {
            JSONArray list = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name=" + enc(q) + "&count=6&language=fr&format=json")).optJSONArray("results");
            for (int i = 0; list != null && i < list.length(); i++) {
                JSONObject x = list.optJSONObject(i);
                if (x == null) continue;
                Place p = new Place();
                p.name = x.optString("name");
                p.area = x.optString("admin1");
                p.country = x.optString("country");
                p.lat = x.optDouble("latitude");
                p.lon = x.optDouble("longitude");
                if (!p.name.isEmpty()) out.add(p);
            }
        } catch (JSONException e) { /* an empty list is an answer */ }
        return out;
    }

    private Net() {}
}
