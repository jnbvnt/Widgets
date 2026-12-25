package io.github.jnbvnt.clock;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** Writes the time and the temperature with round dots: 7 rows for each sign, '#' is a dot that is on. */
final class Led {
    private static final String SIGNS = "0123456789:°\u2212 ";
    private static final String[] DOTS = {
        " ### |#   #|#   #|#   #|#   #|#   #| ### ", " # |## | # | # | # | # |###", " ### |#   #|    #|   # |  #  | #   |#####", " ### |#   #|    #|  ## |    #|#   #| ### ",
        "   # |  ## | # # |#  # |#####|   # |   # ", "#####|#    |#### |    #|    #|#   #| ### ", " ### |#    |#    |#### |#   #|#   #| ### ", "#####|    #|   # |  #  |  #  |  #  |  #  ",
        " ### |#   #|#   #| ### |#   #|#   #| ### ", " ### |#   #|#   #| ####|    #|    #| ### ",
        " | |#| |#| | ", " # |# #| # |   |   |   |   ", "    |    |    |####|    |    |    ", " | | | | | | ",
    };

    /** The 7 rows of the text, or null if it contains an unknown sign. */
    static String[] rows(String text) {
        StringBuilder[] b = new StringBuilder[7];
        for (int y = 0; y < 7; y++) b[y] = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int at = SIGNS.indexOf(Character.isSpaceChar(c) ? ' ' : c == '-' ? '\u2212' : c);
            if (at < 0) return null;
            String[] g = DOTS[at].split("\\|");
            for (int y = 0; y < 7; y++) b[y].append(i > 0 ? " " : "").append(g[y]);
        }
        String[] out = new String[7];
        for (int y = 0; y < 7; y++) out[y] = b[y].toString();
        return out;
    }

    /**
     * White: the widget tints it, to follow the light or the dark mode, or the color of the user.
     * A cell of 24 gives a sharp image at the size of the wide widget. The system scales the bitmap.
     */
    static Bitmap draw(String text) {
        String[] rows = rows(text);
        if (rows == null || rows[0].isEmpty()) return null;
        int cell = 24;
        Bitmap b = Bitmap.createBitmap(rows[0].length() * cell, 7 * cell, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE);
        for (int y = 0; y < 7; y++) for (int x = 0; x < rows[y].length(); x++)
            if (rows[y].charAt(x) == '#') c.drawCircle((x + 0.5f) * cell, (y + 0.5f) * cell, cell * 0.43f, p);
        return b;
    }

    private Led() {}
}
