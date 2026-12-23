package io.github.jnbvnt.stocks;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

final class Fmt {
    static String num(double v, int low, int high) {
        NumberFormat f = NumberFormat.getNumberInstance(Locale.getDefault());
        f.setMinimumFractionDigits(low);
        f.setMaximumFractionDigits(high);
        return f.format(v);
    }

    static String money(double v, String cur, boolean cents) {
        NumberFormat f = NumberFormat.getCurrencyInstance(Locale.getDefault());
        try { f.setCurrency(Currency.getInstance(cur)); } catch (IllegalArgumentException e) { return num(v, cents ? 2 : 0, cents ? 2 : 0) + " " + cur; }
        f.setMinimumFractionDigits(cents ? 2 : 0);
        f.setMaximumFractionDigits(cents ? 2 : 0);
        return f.format(v);
    }

    static String price(double v, String cur) { return money(v, cur, v < 1000); }

    private static String sign(double v) { return v > 0 ? "+" : v < 0 ? "\u2212" : ""; }

    static String pct(double v) {
        double r = Math.round(v * 10) / 10.0;
        int d = Math.abs(r) < 100 ? 1 : 0;
        return sign(r) + num(Math.abs(r), d, d) + "\u00A0%";
    }

    static String gain(double v) {
        double r = Math.round(v * 100) / 100.0;
        return sign(r) + money(Math.abs(r), "EUR", Math.abs(r) < 100);
    }

    /** Accepts "125,50", "125.50" and "1.250,75". -1 if the text is not a number. */
    static double parse(String t) {
        t = t.trim();
        int comma = t.lastIndexOf(','), dot = t.lastIndexOf('.');
        if (comma >= 0 && dot >= 0) t = comma > dot ? t.replace(".", "") : t.replace(",", "");
        t = t.replace(',', '.');
        return t.matches("\\d+(\\.\\d+)?") ? Double.parseDouble(t) : -1;
    }

    private Fmt() {}
}
