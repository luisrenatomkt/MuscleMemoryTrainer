package com.musclememory.utils;

import java.util.Arrays;

/** Lista de doubles sem boxing, usada para acumular medições. */
public final class DoubleList {
    private double[] a = new double[16];
    private int n;

    public void add(double v) {
        if (n == a.length) a = Arrays.copyOf(a, n * 2);
        a[n++] = v;
    }

    public int size() { return n; }
    public double get(int i) { return a[i]; }
    public void clear() { n = 0; }
    public double last() { return n == 0 ? Double.NaN : a[n - 1]; }

    public double mean() {
        if (n == 0) return Double.NaN;
        double s = 0;
        for (int i = 0; i < n; i++) s += a[i];
        return s / n;
    }

    /** Desvio padrão populacional. */
    public double std() {
        if (n < 2) return Double.NaN;
        double m = mean(), s = 0;
        for (int i = 0; i < n; i++) s += (a[i] - m) * (a[i] - m);
        return Math.sqrt(s / n);
    }

    public double min() {
        if (n == 0) return Double.NaN;
        double m = a[0];
        for (int i = 1; i < n; i++) if (a[i] < m) m = a[i];
        return m;
    }

    public double max() {
        if (n == 0) return Double.NaN;
        double m = a[0];
        for (int i = 1; i < n; i++) if (a[i] > m) m = a[i];
        return m;
    }

    /** Consistência 0-100: 100 - coeficiente de variação (desvio/média) * 100, mínimo 0. Exige 3+ amostras. */
    public double consistency() {
        if (n < 3) return Double.NaN;
        double m = mean();
        if (m <= 0) return Double.NaN;
        double cv = std() / m;
        return Math.max(0, 100.0 * (1.0 - cv));
    }
}
