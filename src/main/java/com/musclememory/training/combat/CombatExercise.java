package com.musclememory.training.combat;

import com.musclememory.input.InputManager;
import com.musclememory.input.Signal;
import com.musclememory.input.Signals;
import com.musclememory.statistics.Indicators;
import com.musclememory.training.Exercise;
import com.musclememory.training.TrainingConfig;
import com.musclememory.utils.AimMath;
import com.musclememory.utils.DoubleList;
import com.musclememory.utils.RenderUtil;

import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Exercícios de combate contra um boneco virtual (desenhado no cliente, sem pacotes). O jogador executa
 * manualmente os ataques e movimentos; o mod verifica se a execução cumpriu a condição do exercício.
 */
public class CombatExercise extends Exercise {
    public enum Mode { ATK_STRAFE, ATK_SWITCH, SPRINT, DISTANCE, APPROACH, AIM_MOVE, SEQUENCE }

    private static final double REACH = 3.3;
    private static final double BAND_CENTER = 2.6;

    private final Mode mode;
    private final Random rnd = new Random();

    // boneco
    private double dummyX, dummyY, dummyZ;
    private double phi, omega, orbitT;
    private long nextFlip;
    private int phase;            // 0 = recuar, 1 = aproximar
    private long phaseEnd, nextDrift;
    private double heading, drift;
    private long lastNow;

    // controle de distância
    private double bandHalf;
    private double inBandSec, totalSec, devSum, devSq;
    private long devN;

    // condições de ataque
    private int lastDir;
    private int tapState;         // 0 nenhum, 1 aguardando soltar W, 2 aguardando pressionar W
    private long tapDeadline;
    private final double tapWindowNs;
    private int validHits, invalidHits;

    public CombatExercise(TrainingConfig cfg, Mode mode) {
        super(cfg);
        this.mode = mode;
        this.tapWindowNs = diff.scale(520, 230) * 1e6;
        this.bandHalf = diff.scale(1.0, 0.35);
    }

    @Override
    public boolean timeBased() {
        return mode == Mode.DISTANCE || mode == Mode.APPROACH || super.timeBased();
    }

    private double px() { return RenderUtil.camX(InputManager.get().partial); }
    private double py() { return RenderUtil.camY(InputManager.get().partial) - mc.thePlayer.getEyeHeight(); }
    private double pz() { return RenderUtil.camZ(InputManager.get().partial); }

    @Override
    public void start(long now) {
        lastNow = now;
        double px = px(), pz = pz();
        float yaw = mc.thePlayer.rotationYaw;
        dummyX = px + AimMath.lx(yaw, 0) * 3.0;
        dummyZ = pz + AimMath.lz(yaw, 0) * 3.0;
        dummyY = py();
        phi = Math.atan2(dummyZ - pz, dummyX - px);
        omega = (rnd.nextBoolean() ? 1 : -1) * diff.scale(0.5, 1.6);
        nextFlip = now + flipNs();
        phase = 0;
        phaseEnd = now + phaseNs();
        heading = phi;
        setPrompt();
    }

    private long flipNs() { return (long) ((0.8 + rnd.nextDouble() * 1.5) * 1e9); }
    private long phaseNs() { return (long) ((1.5 + rnd.nextDouble() * 1.7) * 1e9); }

    private String need() {
        switch (mode) {
            case ATK_STRAFE: return "Ataque o boneco enquanto faz strafe (" + Signals.name(Signals.LEFT) + "/" + Signals.name(Signals.RIGHT) + ")";
            case ATK_SWITCH: return "Ataque e TROQUE a direção do strafe a cada golpe";
            case SPRINT: return "Segure " + Signals.name(Signals.FORWARD) + ", ataque e faça o W-tap logo após o golpe";
            case AIM_MOVE: return "Ataque o boneco enquanto se movimenta";
            case APPROACH: return "Mantenha a distância e ataque dentro da faixa";
            case DISTANCE: return "Mantenha a distância do boneco na faixa";
            default:
                int c = reps % 3;
                return c == 0 ? "Sequência: ataque com " + Signals.name(Signals.LEFT)
                        : c == 1 ? "Sequência: ataque com " + Signals.name(Signals.RIGHT)
                        : "Sequência: ataque com " + Signals.name(Signals.FORWARD) + " e faça o W-tap";
        }
    }

    private void setPrompt() {
        prompt = need();
        promptColor = 0xFFAA55;
    }

    // ---------- movimento do boneco ----------
    @Override
    public void update(long now) {
        double dt = Math.min(0.1, (now - lastNow) / 1e9);
        lastNow = now;
        double px = px(), pz = pz();
        dummyY = py();
        if (mode == Mode.DISTANCE || mode == Mode.APPROACH) updateWalker(now, dt, px, pz);
        else updateOrbit(now, dt, px, pz);

        double d = Math.hypot(dummyX - px, dummyZ - pz);
        if (mode == Mode.DISTANCE || mode == Mode.APPROACH) {
            totalSec += dt;
            boolean in = Math.abs(d - BAND_CENTER) <= bandHalf;
            if (in) inBandSec += dt;
            devSum += d;
            devSq += d * d;
            devN++;
            accuracyOverride = totalSec > 0 ? 100.0 * inBandSec / totalSec : Double.NaN;
            subPrompt = String.format(Locale.ROOT, "Distância %.1f  (faixa %.1f - %.1f)", d,
                    BAND_CENTER - bandHalf, BAND_CENTER + bandHalf);
            promptColor = in ? 0x55FF55 : 0xFF5555;
        } else {
            subPrompt = "Golpes válidos: " + validHits + "  |  inválidos: " + invalidHits;
        }
        if (tapState != 0 && now > tapDeadline) {
            error();
            invalidHits++;
            reps++;
            tapState = 0;
            setPrompt();
        }
    }

    private void updateOrbit(long now, double dt, double px, double pz) {
        if (now >= nextFlip) {
            omega = -omega;
            nextFlip = now + flipNs();
        }
        phi += omega * dt;
        orbitT += dt;
        double r = 2.8 + 0.3 * Math.sin(orbitT * 1.3);
        dummyX = px + Math.cos(phi) * r;
        dummyZ = pz + Math.sin(phi) * r;
    }

    private void updateWalker(long now, double dt, double px, double pz) {
        double speed = diff.scale(3.0, 5.2);
        double away = Math.atan2(dummyZ - pz, dummyX - px);
        double dist = Math.hypot(dummyX - px, dummyZ - pz);
        if (now >= phaseEnd) {
            phase = 1 - phase;
            phaseEnd = now + phaseNs();
        }
        if (now >= nextDrift) {
            drift = (rnd.nextDouble() - 0.5) * 0.7;
            nextDrift = now + 1000000000L;
        }
        double dir = phase == 0 ? away + drift : away + Math.PI + drift * 0.3;
        if (phase == 1 && dist <= 1.4) return;
        dummyX += Math.cos(dir) * speed * dt;
        dummyZ += Math.sin(dir) * speed * dt;
    }

    // ---------- ataques ----------
    @Override
    public void onSignal(Signal s) {
        InputManager im = InputManager.get();
        long t = tOf(s);
        if (tapState != 0 && s.id == Signals.FORWARD) {
            if (tapState == 1 && !s.down && t <= tapDeadline) {
                tapState = 2;
            } else if (tapState == 2 && s.down && t <= tapDeadline) {
                tapState = 0;
                hit();
                validHits++;
                reps++;
                setPrompt();
            }
            return;
        }
        if (s.id != Signals.ATTACK || !s.down) return;
        if (mode == Mode.DISTANCE) return;

        double px = px(), pz = pz(), eyeY = py() + mc.thePlayer.getEyeHeight();
        float yaw = mc.thePlayer.rotationYaw, pitch = mc.thePlayer.rotationPitch;
        double tt = AimMath.rayBox(px, eyeY, pz, AimMath.lx(yaw, pitch), AimMath.ly(pitch), AimMath.lz(yaw, pitch),
                dummyX - 0.3, dummyY, dummyZ - 0.3, dummyX + 0.3, dummyY + 1.8, dummyZ + 0.3);
        if (tt < 0 || tt > REACH) {
            miss();
            return;
        }
        boolean left = im.isHeld(Signals.LEFT), right = im.isHeld(Signals.RIGHT);
        boolean fwd = im.isHeld(Signals.FORWARD), back = im.isHeld(Signals.BACK);
        boolean ok;
        boolean needTap = false;
        switch (mode) {
            case ATK_STRAFE:
                ok = left || right;
                break;
            case ATK_SWITCH: {
                int dir = left ? -1 : (right ? 1 : 0);
                ok = dir != 0 && dir != lastDir;
                if (dir != 0) lastDir = dir;
                break;
            }
            case SPRINT:
                ok = fwd;
                needTap = ok;
                break;
            case AIM_MOVE:
                ok = left || right || fwd || back;
                break;
            case APPROACH: {
                double d = Math.hypot(dummyX - px, dummyZ - pz);
                ok = Math.abs(d - BAND_CENTER) <= bandHalf;
                break;
            }
            default: {
                int c = reps % 3;
                ok = c == 0 ? left : (c == 1 ? right : fwd);
                needTap = ok && c == 2;
                break;
            }
        }
        if (!ok) {
            error();
            invalidHits++;
            return;
        }
        if (needTap) {
            tapState = 1;
            tapDeadline = t + (long) tapWindowNs;
            prompt = "Agora: solte e pressione " + Signals.name(Signals.FORWARD) + " (W-tap)";
            promptColor = 0xFFFF55;
            return;
        }
        hit();
        validHits++;
        reps++;
        setPrompt();
    }

    @Override
    public void renderWorld(float pt) {
        RenderUtil.begin3D();
        double rx = dummyX - RenderUtil.camX(pt), ry = dummyY - RenderUtil.camY(pt) + mc.thePlayer.getEyeHeight(),
                rz = dummyZ - RenderUtil.camZ(pt);
        // ry usa o pé do boneco relativo à câmera: posição do pé = dummyY; câmera no olho
        double feetRel = dummyY - RenderUtil.camY(pt);
        RenderUtil.box(rx, feetRel, rz, 0.6, 1.8, 0xE04040, 200);
        RenderUtil.end3D();
    }

    @Override
    protected DoubleList consistencySource() {
        return intervals;
    }

    @Override
    protected void extra(Map<String, Double> m) {
        if (mode == Mode.DISTANCE || mode == Mode.APPROACH) {
            if (totalSec > 0) m.put(Indicators.MOVEMENT, 100.0 * inBandSec / totalSec);
            if (devN > 2) {
                double mean = devSum / devN;
                double sd = Math.sqrt(Math.max(0, devSq / devN - mean * mean));
                // consistência da distância: 100 com desvio 0; 0 com desvio >= 1 bloco
                m.put(Indicators.CONSISTENCY, 100.0 * (1.0 - AimMath.clamp(sd / 1.0, 0, 1)));
            }
        }
        if (mode != Mode.DISTANCE && validHits + invalidHits > 0) {
            m.put(Indicators.COMBAT, 100.0 * validHits / (validHits + invalidHits));
        }
    }
}
