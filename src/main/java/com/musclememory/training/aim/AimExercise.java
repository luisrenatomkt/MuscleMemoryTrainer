package com.musclememory.training.aim;

import com.musclememory.input.InputManager;
import com.musclememory.input.Signal;
import com.musclememory.input.Signals;
import com.musclememory.statistics.Indicators;
import com.musclememory.training.Exercise;
import com.musclememory.training.TrainingConfig;
import com.musclememory.utils.AimMath;
import com.musclememory.utils.DoubleList;
import com.musclememory.utils.RenderUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Treino de mira com alvos virtuais desenhados no cliente (esferas). Os alvos acompanham a posição do
 * jogador, então o exercício funciona em qualquer lugar. Não altera sensibilidade nem simula mouse.
 */
public class AimExercise extends Exercise {
    public enum Mode { STATIC, MOVING, RANDOM, TRACKING, DIRCHANGE, PRECISION, SWITCH, HORIZONTAL, VERTICAL }

    private static final class T {
        double yaw, pitch, dist, r, vyaw, vpitch, cy, cp, ry, rp;
        int color;
        boolean active;
        long spawn;
    }

    private final Mode mode;
    private final boolean tracking, moving;
    private final List<T> ts = new ArrayList<T>();
    private final Random rnd = new Random();
    private final double lifeMs;

    private long lastNow, spawnAt, nextChange, changeT;
    private boolean waiting = true, located, acquired;
    private long locateT;
    private double path, prevDy, totalPath, onTimeSec, totalTimeSec;
    private int reversals, totalReversals;
    private final double[] recent = new double[8];
    private int rpos;
    private final DoubleList locates = new DoubleList(), settles = new DoubleList(), errs = new DoubleList();

    public AimExercise(TrainingConfig cfg, Mode mode) {
        super(cfg);
        this.mode = mode;
        this.tracking = mode == Mode.TRACKING || mode == Mode.DIRCHANGE;
        this.moving = tracking || mode == Mode.MOVING || mode == Mode.HORIZONTAL || mode == Mode.VERTICAL;
        double life = diff.scale(4200, 1600);
        if (mode == Mode.PRECISION) life *= 1.5;
        if (moving) life *= 1.3;
        this.lifeMs = life;
    }

    @Override
    public void start(long now) {
        lastNow = now;
        changeT = now;
        if (tracking) {
            spawnTracking(now);
            prompt = "Mantenha a mira sobre o alvo";
        } else {
            waiting = true;
            spawnAt = now + 600L * 1000000L;
            prompt = "Prepare-se...";
        }
        promptColor = 0xFFFF55;
    }

    // ---------- geometria ----------
    private double ex, ey, ez;

    private void refreshEye() {
        float pt = InputManager.get().partial;
        ex = RenderUtil.camX(pt);
        ey = RenderUtil.camY(pt);
        ez = RenderUtil.camZ(pt);
    }

    private double dx(T t) { return AimMath.lx((float) t.yaw, (float) t.pitch); }
    private double dy(T t) { return AimMath.ly((float) t.pitch); }
    private double dz(T t) { return AimMath.lz((float) t.yaw, (float) t.pitch); }

    /** Ângulo entre a mira atual e o centro do alvo. */
    private double angleTo(T t) {
        float yaw = mc.thePlayer.rotationYaw, pitch = mc.thePlayer.rotationPitch;
        return AimMath.angleDeg(AimMath.lx(yaw, pitch), AimMath.ly(pitch), AimMath.lz(yaw, pitch),
                dx(t), dy(t), dz(t));
    }

    private T newTarget(double yaw, double pitch, double dist, double r) {
        T t = new T();
        t.yaw = yaw;
        t.pitch = AimMath.clamp(pitch, -55, 55);
        t.dist = dist;
        t.r = r;
        t.cy = t.yaw;
        t.cp = t.pitch;
        t.color = 0xFF5050;
        t.active = true;
        return t;
    }

    private double radius(double dist) {
        double base = diff.scale(0.75, 0.28) * (dist / 10.0);
        return mode == Mode.PRECISION ? base * 0.6 : base;
    }

    // ---------- spawn ----------
    private void spawnTracking(long now) {
        ts.clear();
        float py = mc.thePlayer.rotationYaw;
        T t = newTarget(py, 0, 10, radius(10) * 1.2);
        t.ry = 45;
        t.rp = 22;
        setVelocity(t, true);
        ts.add(t);
        waiting = false;
        acquired = false;
        changeT = now;
        nextChange = now + nextChangeNs();
    }

    private long nextChangeNs() {
        double s = (0.6 + rnd.nextDouble() * 1.2) * (1.0 - 0.45 * diff.ordinal() / 4.0);
        return (long) (s * 1e9);
    }

    private void setVelocity(T t, boolean random) {
        double speed = diff.scale(10, 48);
        double a = rnd.nextDouble() * Math.PI * 2;
        t.vyaw = speed * Math.cos(a);
        t.vpitch = speed * Math.sin(a) * 0.5;
    }

    private void spawnClick(long now) {
        float py = mc.thePlayer.rotationYaw, pp = mc.thePlayer.rotationPitch;
        path = 0;
        reversals = 0;
        located = false;
        prevDy = 0;
        if (mode == Mode.SWITCH) {
            if (ts.isEmpty()) {
                double r = radius(10);
                double[] yo = {-40, 0, 40};
                for (int i = 0; i < 3; i++) {
                    T t = newTarget(py + yo[i], pp + (rnd.nextDouble() - 0.5) * 30, 10, r);
                    ts.add(t);
                }
            }
            switchActive(now);
            waiting = false;
            return;
        }
        ts.clear();
        double off = 25 + rnd.nextDouble() * (35 + 15 * diff.ordinal());
        double sign = rnd.nextBoolean() ? 1 : -1;
        double dist = mode == Mode.RANDOM ? 6 + rnd.nextDouble() * 10 : 10;
        double pitch = pp + (rnd.nextDouble() - 0.5) * 2 * (10 + 5 * diff.ordinal());
        double yaw = py + sign * off;
        T t;
        if (mode == Mode.HORIZONTAL) {
            t = newTarget(py + sign * 20, AimMath.clamp(pp, -15, 15), dist, radius(dist));
            t.ry = 45;
            t.rp = 0;
            t.vyaw = -sign * diff.scale(14, 55);
        } else if (mode == Mode.VERTICAL) {
            t = newTarget(py, pp * 0.3, dist, radius(dist));
            t.ry = 0;
            t.rp = 32;
            t.vpitch = (rnd.nextBoolean() ? 1 : -1) * diff.scale(10, 40);
        } else if (mode == Mode.MOVING) {
            t = newTarget(yaw, pitch, dist, radius(dist));
            t.ry = 40;
            t.rp = 18;
            setVelocity(t, true);
        } else {
            t = newTarget(yaw, pitch, dist, radius(dist));
        }
        t.spawn = now;
        ts.add(t);
        waiting = false;
    }

    private void switchActive(long now) {
        int cur = -1;
        for (int i = 0; i < ts.size(); i++) if (ts.get(i).active) cur = i;
        int next;
        do { next = rnd.nextInt(ts.size()); } while (next == cur && ts.size() > 1);
        for (int i = 0; i < ts.size(); i++) {
            T t = ts.get(i);
            t.active = i == next;
            t.color = t.active ? 0xFF5050 : 0x707070;
        }
        ts.get(next).spawn = now;
    }

    private T activeTarget() {
        for (T t : ts) if (t.active) return t;
        return null;
    }

    // ---------- atualização ----------
    private void move(T t, double dt) {
        t.yaw += t.vyaw * dt;
        t.pitch += t.vpitch * dt;
        if (t.yaw > t.cy + t.ry) { t.yaw = t.cy + t.ry; t.vyaw = -t.vyaw; }
        else if (t.yaw < t.cy - t.ry) { t.yaw = t.cy - t.ry; t.vyaw = -t.vyaw; }
        if (t.pitch > t.cp + t.rp) { t.pitch = t.cp + t.rp; t.vpitch = -t.vpitch; }
        else if (t.pitch < t.cp - t.rp) { t.pitch = t.cp - t.rp; t.vpitch = -t.vpitch; }
        t.pitch = AimMath.clamp(t.pitch, -60, 60);
    }

    @Override
    public void update(long now) {
        double dt = Math.min(0.1, (now - lastNow) / 1e9);
        lastNow = now;
        InputManager im = InputManager.get();
        double step = Math.hypot(im.dYaw, im.dPitch);
        recent[rpos] = step;
        rpos = (rpos + 1) & 7;
        refreshEye();
        if (tracking) updateTracking(now, dt); else updateClick(now, dt, step, im);
    }

    private void updateTracking(long now, double dt) {
        T t = ts.isEmpty() ? null : ts.get(0);
        if (t == null) return;
        move(t, dt);
        if (mode == Mode.DIRCHANGE && now >= nextChange) {
            setVelocity(t, true);
            nextChange = now + nextChangeNs();
            acquired = false;
            changeT = now;
        }
        double ang = angleTo(t);
        double angR = Math.toDegrees(Math.asin(Math.min(1.0, t.r / t.dist)));
        boolean on = ang <= angR;
        totalTimeSec += dt;
        if (on) onTimeSec += dt;
        errs.add(ang);
        if (!acquired && on) {
            acquired = true;
            double r = (now - changeT) / 1e6;
            reactions.add(r);
            lastReaction = r;
        }
        accuracyOverride = totalTimeSec > 0 ? 100.0 * onTimeSec / totalTimeSec : Double.NaN;
        t.color = on ? 0x40FF40 : 0xFF5050;
        prompt = on ? "NO ALVO" : "Acompanhe o alvo";
        promptColor = on ? 0x55FF55 : 0xFF5555;
    }

    private void updateClick(long now, double dt, double step, InputManager im) {
        if (waiting) {
            if (now >= spawnAt) spawnClick(now);
            return;
        }
        T a = activeTarget();
        if (a == null) return;
        if (moving) for (T t : ts) move(t, dt);
        path += step;
        float dyaw = im.dYaw;
        if (Math.abs(dyaw) > 0.15) {
            if (Math.abs(prevDy) > 0.15 && Math.signum(dyaw) != Math.signum(prevDy)) reversals++;
            prevDy = dyaw;
        }
        if (!located && angleTo(a) < 12.0) {
            located = true;
            locateT = now;
        }
        prompt = "ACERTE O ALVO";
        promptColor = 0xFF8855;
        subPrompt = "Alvos: " + hits + " acertos  |  " + misses + " erros";
        if ((now - a.spawn) / 1e6 > lifeMs) {
            miss();
            reps++;
            finishTarget(now, a, false);
        }
    }

    private void finishTarget(long now, T a, boolean hit) {
        totalPath += path;
        totalReversals += reversals;
        if (mode == Mode.SWITCH) {
            path = 0;
            reversals = 0;
            located = false;
            switchActive(now);
        } else {
            ts.clear();
            waiting = true;
            double d = diff.scale(900, 350) + rnd.nextDouble() * diff.scale(900, 300);
            spawnAt = now + (long) (d * 1e6);
        }
    }

    @Override
    public void onSignal(Signal s) {
        if (s.id != Signals.ATTACK || !s.down || tracking || waiting) return;
        T a = activeTarget();
        if (a == null) return;
        long t = tOf(s);
        refreshEye();
        float yaw = mc.thePlayer.rotationYaw, pitch = mc.thePlayer.rotationPitch;
        double lx = AimMath.lx(yaw, pitch), ly = AimMath.ly(pitch), lz = AimMath.lz(yaw, pitch);
        T found = null;
        for (T tg : ts) {
            double tx = ex + dx(tg) * tg.dist, ty = ey + dy(tg) * tg.dist, tz = ez + dz(tg) * tg.dist;
            if (AimMath.raySphere(ex, ey, ez, lx, ly, lz, tx, ty, tz, tg.r) >= 0) { found = tg; break; }
        }
        if (found == null) {
            miss();
        } else if (found != a) {
            error();
        } else {
            double rt = (t - a.spawn) / 1e6;
            reactions.add(rt);
            lastReaction = rt;
            locates.add(located ? (locateT - a.spawn) / 1e6 : rt);
            double sum = 0;
            for (double v : recent) sum += v;
            settles.add(sum / recent.length);
            hit();
            reps++;
            finishTarget(t, a, true);
        }
    }

    @Override
    public void renderWorld(float pt) {
        if (ts.isEmpty()) return;
        RenderUtil.begin3D();
        for (T t : ts) {
            RenderUtil.sphere(dx(t) * t.dist, dy(t) * t.dist, dz(t) * t.dist, t.r, t.color, 235);
        }
        RenderUtil.end3D();
    }

    @Override
    protected DoubleList consistencySource() {
        return reactions;
    }

    @Override
    protected void extra(Map<String, Double> m) {
        if (!tracking) {
            if (totalPath > 0) m.put(Indicators.PATH, totalPath);
            if (hits > 0) m.put(Indicators.REVERSALS, (double) totalReversals);
            put(m, Indicators.LOCATE, locates.mean());
            if (settles.size() > 0) {
                // estabilidade = 100 quando a mira está parada no clique; 0 com 3° ou mais de movimento por frame
                m.put(Indicators.AIM_STABILITY, 100.0 * (1.0 - AimMath.clamp(settles.mean() / 3.0, 0, 1)));
            }
        } else if (errs.size() > 0) {
            // estabilidade do rastreio = 100 com erro angular médio 0°; 0 com 6° ou mais
            m.put(Indicators.AIM_STABILITY, 100.0 * (1.0 - AimMath.clamp(errs.mean() / 6.0, 0, 1)));
        }
    }
}
