package io.github.jnbvnt.ui;

import android.content.Context;
import android.widget.RemoteViews;

/**
 * The color of each widget on the home screen. The user chooses one color per instance.
 * The value SYSTEM makes the widget follow the system: the light or the dark theme.
 */
public final class Ink {
    /** The widget follows the system: the choice by default. */
    public static final int SYSTEM = 0;

    private static final String FILE = "couleurs";

    /** The color that the user chose for this instance, or SYSTEM. */
    public static int read(Context c, int id) {
        return c.getSharedPreferences(FILE, 0).getInt(String.valueOf(id), SYSTEM);
    }

    public static void write(Context c, int id, int color) {
        c.getSharedPreferences(FILE, 0).edit().putInt(String.valueOf(id), color).commit();
    }

    /** Removes the color of an instance that the user removed from the home screen. */
    public static void clear(Context c, int id) {
        c.getSharedPreferences(FILE, 0).edit().remove(String.valueOf(id)).commit();
    }

    /** Tints an image: the color of the user, or a color of the system. */
    public static void tint(RemoteViews v, int view, int user, int system) {
        if (user == SYSTEM) v.setColor(view, "setColorFilter", system);   // a color of the resources: it follows the theme
        else v.setInt(view, "setColorFilter", user);                     // a color of the user: a number, not a resource
    }

    private Ink() {}
}
