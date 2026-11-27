package com.musclememory.utils;

/** Matemática de mira: vetores de olhar, ângulos e interseções raio/esfera/caixa. */
public final class AimMath {
    private AimMath() {}

    public static double lx(float yaw, float pitch) {
        return -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
    }

    public static double ly(float pitch) {
        return -Math.sin(Math.toRadians(pitch));
    }

    public static double lz(float yaw, float pitch) {
        return Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
    }

    public static float wrap(float a) {
        a %= 360f;
        if (a >= 180f) a -= 360f;
        if (a < -180f) a += 360f;
        return a;
    }

    public static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    public static double angleDeg(double ax, double ay, double az, double bx, double by, double bz) {
        double la = Math.sqrt(ax * ax + ay * ay + az * az);
        double lb = Math.sqrt(bx * bx + by * by + bz * bz);
        if (la == 0 || lb == 0) return 0;
        double c = (ax * bx + ay * by + az * bz) / (la * lb);
        return Math.toDegrees(Math.acos(clamp(c, -1, 1)));
    }

    /** Distância t ao longo do raio (direção normalizada) até a esfera, ou -1 se não acerta. */
    public static double raySphere(double ox, double oy, double oz, double dx, double dy, double dz,
                                   double cx, double cy, double cz, double r) {
        double mx = ox - cx, my = oy - cy, mz = oz - cz;
        double b = mx * dx + my * dy + mz * dz;
        double c = mx * mx + my * my + mz * mz - r * r;
        if (c > 0 && b > 0) return -1;
        double disc = b * b - c;
        if (disc < 0) return -1;
        double t = -b - Math.sqrt(disc);
        return t < 0 ? 0 : t;
    }

    /** Distância t ao longo do raio até a caixa alinhada aos eixos, ou -1. */
    public static double rayBox(double ox, double oy, double oz, double dx, double dy, double dz,
                                double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double tmin = 0, tmax = Double.MAX_VALUE;
        double[] o = {ox, oy, oz}, d = {dx, dy, dz}, lo = {minX, minY, minZ}, hi = {maxX, maxY, maxZ};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                if (o[i] < lo[i] || o[i] > hi[i]) return -1;
            } else {
                double t1 = (lo[i] - o[i]) / d[i], t2 = (hi[i] - o[i]) / d[i];
                if (t1 > t2) { double t = t1; t1 = t2; t2 = t; }
                if (t1 > tmin) tmin = t1;
                if (t2 < tmax) tmax = t2;
                if (tmin > tmax) return -1;
            }
        }
        return tmin;
    }
}
