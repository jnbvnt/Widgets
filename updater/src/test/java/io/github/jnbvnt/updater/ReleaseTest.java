package io.github.jnbvnt.updater;

import static org.junit.Assert.*;

import org.json.JSONArray;
import org.junit.Test;

public class ReleaseTest {
    private static final String HOME = "https://github.com/o/r/releases/download/", SHA = "sha256:" + "a".repeat(64);

    private static String release(String app, String version, String home, String sha, String more) {
        return "{\"tag_name\":\"" + app + "-v" + version + "\"" + more + ",\"assets\":[{\"name\":\"" + app + "-" + version + ".apk\",\"digest\":\"" + sha
            + "\",\"browser_download_url\":\"" + home + app + "-v" + version + "/" + app + "-" + version + ".apk\"}]}";
    }

    private static String pick(String installed, String... list) throws Exception {
        Release r = Release.newest(new JSONArray("[" + String.join(",", list) + "]"), "demo", installed, HOME);
        return r == null ? null : r.version;
    }

    @Test public void takesTheHighestVersionInAnyOrder() throws Exception {
        assertEquals("1.10.0", pick("1.2.0", release("demo", "1.9.0", HOME, SHA, ""), release("demo", "1.10.0", HOME, SHA, ""), release("demo", "1.2.1", HOME, SHA, "")));
    }

    @Test public void ignoresTheSameOrAnOlderVersion() throws Exception {
        assertNull(pick("1.2.0", release("demo", "1.2.0", HOME, SHA, ""), release("demo", "1.1.9", HOME, SHA, "")));
    }

    @Test public void ignoresOtherAppsAndDrafts() throws Exception {
        assertNull(pick("1.0.0", release("other", "9.0.0", HOME, SHA, ""), release("demo-two", "9.0.0", HOME, SHA, ""), release("demo", "2.0.0", HOME, SHA, ",\"draft\":true"), release("demo", "2.0.0", HOME, SHA, ",\"prerelease\":true")));
    }

    @Test public void refusesAnotherSourceOrNoChecksum() throws Exception {
        assertNull(pick("1.0.0", release("demo", "2.0.0", "https://example.com/", SHA, ""), release("demo", "3.0.0", HOME, "", "")));
    }

    @Test public void readsVersions() {
        assertEquals(1002003, Release.code("1.2.3"));
        assertEquals(-1, Release.code("1.2"));
        assertEquals(-1, Release.code("1.2.3-beta"));
    }
}
