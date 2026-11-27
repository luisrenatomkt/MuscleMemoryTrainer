package com.musclememory.training;

import com.musclememory.input.InputManager;
import com.musclememory.input.Signal;
import com.musclememory.input.Signals;
import com.musclememory.statistics.Indicators;

import java.util.Map;
import java.util.Random;

/**
 * Motor de exercícios por sequência: o jogador reproduz manualmente uma sequência de entradas
 * (soltar/pressionar teclas, trocar slot, usar item). Mede intervalos, erros e consistência.
 */
public class SequenceExercise extends Exercise {
    public static final class Step {
        public final int id;
        public final boolean down;
        public final int slot;
        public final String label;
        public final String tag;

        public Step(int id, boolean down, int slot, String label, String tag) {
            this.id = id;
            this.down = down;
            this.slot = slot;
            this.label = label;
            this.tag = tag;
        }
    }

    public static Step down(int id) {
        return new Step(id, true, -1, "Pressione " + Signals.name(id), "+" + Signals.name(id));
    }

    public static Step up(int id) {
        return new Step(id, false, -1, "Solte " + Signals.name(id), "-" + Signals.name(id));
    }

    public static Step slot(int slot, String label) {
        return new Step(Signals.SLOT, true, slot, label, "[" + (slot + 1) + "]");
    }

    public static Step use(String label) {
        return new Step(Signals.USE, true, -1, label, "USAR");
    }

    private final Step[] fixed;
    private final int[] startHeld;
    private final boolean cued;
    private final boolean[] watch = new boolean[Signals.COUNT];
    private final boolean[] watchUp = new boolean[Signals.COUNT];
    protected final double windowMs;
    private final long timeoutNs, cueMinNs, cueRangeNs;
    protected final Random rnd = new Random();

    protected Step[] cur;
    protected int idx;
    private long lastT = -1, refT, cueT, nextCueAt;
    private boolean repError, waitStart = true, waiting;

    public SequenceExercise(TrainingConfig cfg, Step[] fixed, int[] startHeld, boolean cued,
                            int[] watchIds, int[] upIds) {
        super(cfg);
        this.fixed = fixed;
        this.startHeld = startHeld;
        this.cued = cued;
        for (int id : watchIds) watch[id] = true;
        for (int id : upIds) watchUp[id] = true;
        this.windowMs = diff.scale(700, 150);
        this.timeoutNs = 6000L * 1000000L;
        this.cueMinNs = (long) (diff.scale(1400, 600) * 1e6);
        this.cueRangeNs = (long) (diff.scale(1600, 900) * 1e6);
    }

    protected Step[] buildRep() { return fixed; }
    protected void onCue(long now) {}
    protected void onStepDone(Step s, long t) {}

    @Override
    public void start(long now) {
        lastT = -1;
        refT = now;
        if (startHeld.length == 0) {
            waitStart = false;
            beginRep(now);
        } else {
            waitStart = true;
        }
    }

    private boolean heldOk() {
        for (int id : startHeld) if (!InputManager.get().isHeld(id)) return false;
        return true;
    }

    private String heldNames() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < startHeld.length; i++) {
            if (i > 0) sb.append(" + ");
            sb.append(Signals.name(startHeld[i]));
        }
        return sb.toString();
    }

    private void beginRep(long now) {
        cur = buildRep();
        idx = 0;
        repError = false;
        refT = now;
        if (cued) {
            waiting = true;
            nextCueAt = now + cueMinNs + (long) (rnd.nextDouble() * cueRangeNs);
            prompt = "Aguarde o sinal...";
            subPrompt = "";
            promptColor = 0xAAAAAA;
        } else {
            waiting = false;
            updatePrompt();
        }
    }

    private void updatePrompt() {
        prompt = cur[idx].label;
        promptColor = 0x55FF55;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cur.length; i++) {
            if (i > 0) sb.append("\u00a77 > ");
            sb.append(i == idx ? "\u00a7e" : (i < idx ? "\u00a7a" : "\u00a77")).append(cur[i].tag);
        }
        subPrompt = sb.toString();
    }

    @Override
    public void update(long now) {
        if (waitStart) {
            if (heldOk()) {
                waitStart = false;
                beginRep(now);
            } else {
                prompt = "Posição inicial: segure " + heldNames();
                subPrompt = "";
                promptColor = 0xFFFF55;
            }
            return;
        }
        if (waiting) {
            if (now >= nextCueAt) {
                waiting = false;
                cueT = now;
                refT = now;
                onCue(now);
                updatePrompt();
            }
            return;
        }
        if (now - refT > timeoutNs) {
            error();
            repError = true;
            refT = now;
        }
    }

    @Override
    public void onSignal(Signal s) {
        if (waitStart || waiting || cur == null) return;
        if (s.id < 0 || s.id >= Signals.COUNT || !watch[s.id]) return;
        if (!s.down && !watchUp[s.id]) return;
        Step e = cur[idx];
        long t = tOf(s);
        if (s.id == e.id && s.down == e.down && (e.slot < 0 || s.slot == e.slot)) {
            if (idx == 0 && cued) {
                double r = (t - cueT) / 1e6;
                reactions.add(r);
                lastReaction = r;
            } else if (lastT >= 0) {
                double iv = (t - lastT) / 1e6;
                intervals.add(iv);
                timedSteps++;
                if (iv <= windowMs) onTime++;
                lastReaction = iv;
            }
            lastT = t;
            refT = t;
            stepsOk++;
            onStepDone(e, t);
            idx++;
            if (idx >= cur.length) {
                reps++;
                if (repError) miss(); else hit();
                beginRep(t);
            } else {
                updatePrompt();
            }
        } else {
            error();
            repError = true;
        }
    }

    @Override
    protected void extra(Map<String, Double> m) {
        if (timedSteps > 0) m.put(Indicators.INPUT_TIMING, 100.0 * onTime / timedSteps);
        if (cfg.info.module == TrainingModule.MOVEMENT && stepsOk + errors > 0) {
            m.put(Indicators.MOVEMENT, 100.0 * stepsOk / (stepsOk + errors));
        }
    }
}
