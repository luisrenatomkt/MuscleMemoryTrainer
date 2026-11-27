package com.musclememory.statistics;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Filtros e comparações sobre a lista de sessões. */
public final class StatsQuery {
    private StatsQuery() {}

    /** period: 0 = hoje, 1 = últimos 7 dias, 2 = geral. module "ALL" = todos; exercise null = todos. */
    public static List<Session> filter(List<Session> all, String module, String exercise, int period) {
        List<Session> out = new ArrayList<Session>();
        long now = System.currentTimeMillis();
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long startToday = cal.getTimeInMillis();
        long from = period == 0 ? startToday : (period == 1 ? now - 7L * 86400000L : 0L);
        for (Session s : all) {
            if (s.timestamp < from) continue;
            if (!"ALL".equals(module) && !module.equals(s.module)) continue;
            if (exercise != null && !exercise.equals(s.exercise)) continue;
            out.add(s);
        }
        return out;
    }

    public static double[] series(List<Session> sessions, String key) {
        int n = 0;
        for (Session s : sessions) if (s.metrics.containsKey(key)) n++;
        double[] v = new double[n];
        int i = 0;
        for (Session s : sessions) {
            Double d = s.metrics.get(key);
            if (d != null) v[i++] = d;
        }
        return v;
    }

    public static double mean(double[] v) {
        if (v.length == 0) return Double.NaN;
        double s = 0;
        for (double d : v) s += d;
        return s / v.length;
    }

    /** Duas últimas sessões do mesmo exercício e dificuldade (penúltima, última), ou null. */
    public static Session[] lastTwo(List<Session> all, String module, String exercise) {
        Session last = null, prev = null;
        for (int i = all.size() - 1; i >= 0; i--) {
            Session s = all.get(i);
            if (!"ALL".equals(module) && !module.equals(s.module)) continue;
            if (exercise != null && !exercise.equals(s.exercise)) continue;
            if (last == null) { last = s; continue; }
            if (s.exercise.equals(last.exercise) && s.difficulty == last.difficulty) { prev = s; break; }
        }
        return last == null || prev == null ? null : new Session[]{prev, last};
    }
}
