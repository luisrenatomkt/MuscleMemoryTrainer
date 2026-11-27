package com.musclememory.statistics;

import com.musclememory.utils.Fmt;

import java.util.LinkedHashMap;
import java.util.Map;

/** Agregados persistidos em statistics.json (histórico diário, semanal e geral). */
public class Statistics {
    public Map<String, ModuleTotals> modules = new LinkedHashMap<String, ModuleTotals>();
    public Map<String, DayTotals> days = new LinkedHashMap<String, DayTotals>();

    public static class ModuleTotals {
        public int sessions;
        public double seconds;
        public int reps;
        public int errors;
        /** indicador -> {soma, contagem} */
        public Map<String, double[]> ind = new LinkedHashMap<String, double[]>();
    }

    public static class DayTotals {
        public int sessions;
        public double seconds;
        public Map<String, Integer> byModule = new LinkedHashMap<String, Integer>();
    }

    public void add(Session s) {
        ModuleTotals m = modules.get(s.module);
        if (m == null) { m = new ModuleTotals(); modules.put(s.module, m); }
        m.sessions++;
        m.seconds += s.durationSec;
        m.reps += s.reps;
        m.errors += s.errors;
        for (Map.Entry<String, Double> e : s.metrics.entrySet()) {
            double[] a = m.ind.get(e.getKey());
            if (a == null) { a = new double[2]; m.ind.put(e.getKey(), a); }
            a[0] += e.getValue();
            a[1] += 1;
        }
        String day = Fmt.day(s.timestamp);
        DayTotals d = days.get(day);
        if (d == null) { d = new DayTotals(); days.put(day, d); }
        d.sessions++;
        d.seconds += s.durationSec;
        Integer c = d.byModule.get(s.module);
        d.byModule.put(s.module, c == null ? 1 : c + 1);
    }

    public double average(String module, String key) {
        ModuleTotals m = modules.get(module);
        if (m == null) return Double.NaN;
        double[] a = m.ind.get(key);
        return a == null || a[1] == 0 ? Double.NaN : a[0] / a[1];
    }
}
