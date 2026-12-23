package io.github.jnbvnt.updater;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.view.View;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.json.JSONArray;
import org.json.JSONException;

/**
 * Finds a newer version of the app in the GitHub Releases and installs it.
 * It uses no token, so the repository must be public. Android asks the user to confirm,
 * and refuses a file that does not have the same signature as the installed app.
 */
public final class Updater {
    private static final String REPO = "jnbvnt/Widgets";
    private static final String LIST = "https://api.github.com/repos/" + REPO + "/releases?per_page=100";
    private static final String DOWNLOADS = "https://github.com/" + REPO + "/releases/download/";
    private static final long MOST = 100_000_000;

    /** Shows the line when an update is available. A tap on the line starts the installation. */
    public static void attach(Activity a, TextView line, String app) {
        Context c = a.getApplicationContext();
        line.setVisibility(View.GONE);
        new Thread(() -> {
            Release r;
            try { r = find(c, app); } catch (IOException | JSONException e) { return; }   // no network or no access: no line
            if (r == null) return;
            a.runOnUiThread(() -> {
                line.setText(a.getString(R.string.updater_ready, r.version));
                line.setVisibility(View.VISIBLE);
                line.setOnClickListener(v -> start(a, line, r));
            });
        }).start();
    }

    private static void start(Activity a, TextView line, Release r) {
        Context c = a.getApplicationContext();
        line.setEnabled(false);
        line.setText(R.string.updater_loading);
        new Thread(() -> {
            boolean ok;
            try { install(c, r); ok = true; } catch (IOException | RuntimeException e) { ok = false; }
            int text = ok ? R.string.updater_confirm : R.string.updater_failed;
            a.runOnUiThread(() -> { line.setText(text); line.setEnabled(true); });
        }).start();
    }

    private static Release find(Context c, String app) throws IOException, JSONException {
        String installed;
        try { installed = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (PackageManager.NameNotFoundException e) { throw new IOException(e); }
        HttpURLConnection h = open(LIST);
        h.setRequestProperty("Accept", "application/vnd.github+json");
        try (InputStream in = body(h)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            copy(in, out, null, 5_000_000);
            return Release.newest(new JSONArray(new String(out.toByteArray(), StandardCharsets.UTF_8)), app, installed, DOWNLOADS);
        } finally { h.disconnect(); }
    }

    private static void install(Context c, Release r) throws IOException {
        PackageInstaller installer = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        p.setAppPackageName(c.getPackageName());
        int id = installer.createSession(p);
        boolean sent = false;
        try (PackageInstaller.Session s = installer.openSession(id)) {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            HttpURLConnection h = open(r.url);
            try (InputStream in = body(h); OutputStream out = s.openWrite("app", 0, -1)) {
                copy(in, out, sha, MOST);
                s.fsync(out);
            } finally { h.disconnect(); }
            StringBuilder hex = new StringBuilder();
            for (byte b : sha.digest()) hex.append(String.format("%02x", b));
            if (!hex.toString().equals(r.sha256)) throw new IOException("wrong checksum");
            // Mutable: Android adds the status to the intent
            PendingIntent answer = PendingIntent.getBroadcast(c, id, new Intent(c, InstallReceiver.class), PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            s.commit(answer.getIntentSender());
            sent = true;
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        } finally { if (!sent) installer.abandonSession(id); }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setRequestProperty("User-Agent", "Widgets-Updater");
        return h;
    }

    private static InputStream body(HttpURLConnection h) throws IOException {
        if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
        return h.getInputStream();
    }

    private static void copy(InputStream in, OutputStream out, MessageDigest sha, long most) throws IOException {
        byte[] b = new byte[65536];
        long all = 0;
        for (int n; (n = in.read(b)) > 0; ) {
            if ((all += n) > most) throw new IOException("too long");
            out.write(b, 0, n);
            if (sha != null) sha.update(b, 0, n);
        }
    }

    private Updater() {}
}
