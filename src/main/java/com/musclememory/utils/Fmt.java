package com.musclememory.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class Fmt {
    public static final String NA = "indisponível";

    private Fmt() {}

    public static boolean ok(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    public static String f(double v, int d) {
        if (!ok(v)) return NA;
        return String.format(Locale.ROOT, "%." + d + "f", v);
    }

    public static String pct(double v) { return ok(v) ? f(v, 1) + "%" : NA; }
    public static String ms(double v) { return ok(v) ? f(v, 0) + " ms" : NA; }

    public static String dur(double sec) {
        int s = (int) Math.round(Math.max(0, sec));
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    public static String dateTime(long ts) {
        return new SimpleDateFormat("dd/MM HH:mm", Locale.ROOT).format(new Date(ts));
    }

    public static String day(long ts) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(ts));
    }
}
