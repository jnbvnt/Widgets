package io.github.jnbvnt.updater;

import org.json.JSONArray;
import org.json.JSONObject;

/** One release of one app. The tag is "app-v1.2.0" and the file is "app-1.2.0.apk". */
final class Release {
    final String version, url, sha256;

    private Release(String version, String url, String sha256) { this.version = version; this.url = url; this.sha256 = sha256; }

    /** The newest release of the app that is newer than the installed version, or null. */
    static Release newest(JSONArray releases, String app, String installed, String downloads) {
        Release best = null;
        for (int i = 0; i < releases.length(); i++) {
            JSONObject r = releases.optJSONObject(i);
            if (r == null || r.optBoolean("draft") || r.optBoolean("prerelease")) continue;
            String tag = r.optString("tag_name"), start = app + "-v";
            if (!tag.startsWith(start)) continue;
            String version = tag.substring(start.length());
            if (code(version) <= code(best == null ? installed : best.version)) continue;
            JSONArray files = r.optJSONArray("assets");
            for (int k = 0; files != null && k < files.length(); k++) {
                JSONObject f = files.optJSONObject(k);
                String url = f.optString("browser_download_url"), digest = f.optString("digest");
                // Only this repository, only this app, only with a checksum
                if (f.optString("name").equals(app + "-" + version + ".apk") && url.startsWith(downloads) && digest.matches("sha256:[0-9a-f]{64}"))
                    best = new Release(version, url, digest.substring(7));
            }
        }
        return best;
    }

    /** The same rule as versionCode in gradle/widget-app.gradle. -1 if the text is not a version. */
    static long code(String version) {
        if (!version.matches("\\d{1,4}\\.\\d{1,3}\\.\\d{1,3}")) return -1;
        String[] p = version.split("\\.");
        return Long.parseLong(p[0]) * 1000000 + Long.parseLong(p[1]) * 1000 + Long.parseLong(p[2]);
    }
}
