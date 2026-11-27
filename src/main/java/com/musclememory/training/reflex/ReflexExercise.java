package com.musclememory.training.reflex;

import com.musclememory.input.InputManager;
import com.musclememory.input.Signal;
import com.musclememory.input.Signals;
import com.musclememory.statistics.Indicators;
import com.musclememory.training.Exercise;
import com.musclememory.training.TrainingConfig;
import com.musclememory.utils.AimMath;
import com.musclememory.utils.DoubleList;
import com.musclememory.utils.RenderUtil;
import com.musclememory.utils.Ui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;

import java.util.Map;
import java.util.Random;

/**
 * Treino de reflexos. Mede o intervalo entre o estímulo e a primeira resposta física do jogador
 * (velocidade) separadamente de acertar o comando/alvo correto (precisão).
 */
public class ReflexExercise extends Exercise {
    public enum Mode { STIMULUS, COMMAND, DIRECTION, ATTENTION, AIMFLASH }

    private static final int[] ALL_CMDS = {Signals.LEFT, Signals.RIGHT, Signals.ATTACK, Signals.JUMP, Signals.FORWARD, Signals.BACK};
    private static final int[] DIR_CMDS = {Signals.LEFT, Signals.RIGHT, Signals.FORWARD, Signals.BACK};

    private final Mode mode;
    private final Random rnd = new Random();
    private final double timeoutMs;
    private boolean cueActive, go = true, moveSeen;
    private int cueId;
    private long cueT, nextCueAt, lastNow;
    private double tYaw, tPitch, tDist = 10, tR;
    private final DoubleList hitTimes = new DoubleList();
    private int falseStarts;

    public ReflexExercise(TrainingConfig cfg, Mode mode) {
        super(cfg);
        this.mode = mode;
        this.timeoutMs = diff.scale(1800, 700);
    }

    @Override
    public void start(long now) {
        lastNow = now;
        scheduleCue(now);
    }

    private void scheduleCue(long now) {
        cueActive = false;
        long d = (long) ((diff.scale(2200, 900) + rnd.nextDouble() * diff.scale(1800, 800)) * 1e6);
        nextCueAt = now + d;
        prompt = "Espere o sinal...";
        subPrompt = "Reflexos: " + hits + " certos  |  " + (misses + errors) + " erros";
        promptColor = 0xAAAAAA;
    }

    private int[] cmds() {
        int n = Math.min(ALL_CMDS.length, 3 + diff.ordinal());
        int[] c = new int[n];
        System.arraycopy(ALL_CMDS, 0, c, 0, n);
        return c;
    }

    private static String cmdName(int id) {
        return id == Signals.ATTACK ? "CLIQUE" : id == Signals.JUMP ? "PULO" : Signals.name(id);
    }

    private void fireCue(long now) {
        cueActive = true;
        cueT = now;
        moveSeen = false;
        switch (mode) {
            case STIMULUS:
                prompt = "CLIQUE!";
                promptColor = 0x55FF55;
                break;
            case COMMAND: {
                int[] c = cmds();
                cueId = c[rnd.nextInt(c.length)];
                prompt = "APERTE: " + cmdName(cueId);
                promptColor = 0x55AAFF;
                break;
            }
            case DIRECTION: {
                cueId = DIR_CMDS[rnd.nextInt(DIR_CMDS.length)];
                String w = cueId == Signals.LEFT ? "<<< ESQUERDA" : cueId == Signals.RIGHT ? "DIREITA >>>"
                        : cueId == Signals.FORWARD ? "^ FRENTE ^" : "v TRÁS v";
                prompt = w + " (" + Signals.name(cueId) + ")";
                promptColor = 0xFFAA33;
                break;
            }
            case ATTENTION:
                go = rnd.nextDouble() < 0.7;
                prompt = go ? "GO: CLIQUE!" : "STOP: NÃO CLIQUE";
                promptColor = go ? 0x55FF55 : 0xFF5555;
                break;
            default: {
                float py = mc.thePlayer.rotationYaw, pp = mc.thePlayer.rotationPitch;
                double off = 30 + rnd.nextDouble() * 60;
                tYaw = py + (rnd.nextBoolean() ? off : -off);
                tPitch = AimMath.clamp(pp + (rnd.nextDouble() - 0.5) * 40, -50, 50);
                tDist = 8 + rnd.nextDouble() * 6;
                tR = diff.scale(0.8, 0.35) * tDist / 10.0;
                prompt = "ALVO!";
                promptColor = 0xFF8855;
            }
        }
    }

    @Override
    public void update(long now) {
        lastNow = now;
        if (!cueActive) {
            if (now >= nextCueAt) fireCue(now);
            return;
        }
        double el = (now - cueT) / 1e6;
        if (mode == Mode.AIMFLASH && !moveSeen) {
            InputManager im = InputManager.get();
            if (Math.hypot(im.dYaw, im.dPitch) > 0.6) {
                moveSeen = true;
                reactions.add(el);
                lastReaction = el;
            }
        }
        if (mode == Mode.ATTENTION && !go) {
            if (el >= timeoutMs * 0.7) { hit(); reps++; scheduleCue(now); }
            return;
        }
        if (el > timeoutMs) {
            miss();
            reps++;
            scheduleCue(now);
        }
    }

    private boolean watched(int id) {
        switch (mode) {
            case STIMULUS: case ATTENTION: case AIMFLASH: return id == Signals.ATTACK;
            case DIRECTION:
                return id == Signals.LEFT || id == Signals.RIGHT || id == Signals.FORWARD || id == Signals.BACK;
            default:
                for (int c : cmds()) if (c == id) return true;
                return false;
        }
    }

    @Override
    public void onSignal(Signal s) {
        if (!s.down || s.id >= Signals.BOUND || !watched(s.id)) return;
        long t = tOf(s);
        if (!cueActive) {
            // resposta antes do estímulo
            error();
            falseStarts++;
            nextCueAt = Math.max(nextCueAt, t + 1000000000L);
            return;
        }
        double rt = (t - cueT) / 1e6;
        switch (mode) {
            case STIMULUS:
                reactions.add(rt); lastReaction = rt; hit(); reps++; scheduleCue(t);
                break;
            case COMMAND: case DIRECTION:
                reactions.add(rt); lastReaction = rt;
                if (s.id == cueId) hit(); else miss();
                reps++;
                scheduleCue(t);
                break;
            case ATTENTION:
                if (go) { reactions.add(rt); lastReaction = rt; hit(); } else { miss(); }
                reps++;
                scheduleCue(t);
                break;
            default: {
                float yaw = mc.thePlayer.rotationYaw, pitch = mc.thePlayer.rotationPitch;
                float pt = InputManager.get().partial;
                double ex = RenderUtil.camX(pt), ey = RenderUtil.camY(pt), ez = RenderUtil.camZ(pt);
                double tx = ex + AimMath.lx((float) tYaw, (float) tPitch) * tDist;
                double ty = ey + AimMath.ly((float) tPitch) * tDist;
                double tz = ez + AimMath.lz((float) tYaw, (float) tPitch) * tDist;
                double h = AimMath.raySphere(ex, ey, ez, AimMath.lx(yaw, pitch), AimMath.ly(pitch),
                        AimMath.lz(yaw, pitch), tx, ty, tz, tR);
                if (h >= 0) {
                    if (!moveSeen) { reactions.add(rt); lastReaction = rt; moveSeen = true; }
                    hitTimes.add(rt);
                    hit();
                    reps++;
                    scheduleCue(t);
                } else {
                    miss();
                }
            }
        }
    }

    @Override
    public void renderWorld(float pt) {
        if (mode != Mode.AIMFLASH || !cueActive) return;
        RenderUtil.begin3D();
        RenderUtil.sphere(AimMath.lx((float) tYaw, (float) tPitch) * tDist, AimMath.ly((float) tPitch) * tDist,
                AimMath.lz((float) tYaw, (float) tPitch) * tDist, tR, 0xFF8844, 235);
        RenderUtil.end3D();
    }

    @Override
    public void renderOverlay(ScaledResolution sr, FontRenderer fr) {
        if (cueActive && mode != Mode.AIMFLASH) {
            int cx = sr.getScaledWidth() / 2, y = sr.getScaledHeight() / 2 - 72;
            Gui.drawRect(cx - 120, y - 6, cx + 120, y + 32, 0xCC000000 | promptColor);
        }
        super.renderOverlay(sr, fr);
    }

    @Override
    protected DoubleList consistencySource() {
        return reactions;
    }

    @Override
    protected void extra(Map<String, Double> m) {
        put(m, "timeToHitMs", hitTimes.mean());
        if (falseStarts > 0) m.put("falseStarts", (double) falseStarts);
    }
}
