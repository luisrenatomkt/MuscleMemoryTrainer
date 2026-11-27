package com.musclememory.training.soup;

import com.musclememory.input.Signal;
import com.musclememory.input.Signals;
import com.musclememory.statistics.Indicators;
import com.musclememory.training.Exercise;
import com.musclememory.training.TrainingConfig;
import com.musclememory.utils.DoubleList;

import java.util.Map;

/**
 * Recraft manual de sopa e organização de inventário. Todo o processo é feito pelo jogador; o mod apenas
 * observa o inventário (pegar, arrastar/colocar no crafting, retirar o resultado) e mede tempos e erros.
 */
public class InventoryExercise extends Exercise {
    public enum Mode { RECRAFT, ORGANIZE }

    private final Mode mode;
    private long cycleStart = -1, lastAct = -1, openT = -1, lastCraftT = -1;
    private boolean firstAfterOpen;
    private int cycleErrors;
    private final DoubleList cycles = new DoubleList(), openToFirst = new DoubleList(), lastToClose = new DoubleList();
    private int picks, places;

    public InventoryExercise(TrainingConfig cfg, Mode mode) {
        super(cfg);
        this.mode = mode;
    }

    @Override public boolean allowsGui() { return true; }

    @Override
    public void start(long now) {
        prompt = mode == Mode.RECRAFT ? "Abra o inventário e faça o recraft de sopa" : "Mova sopas do inventário para a hotbar";
        subPrompt = mode == Mode.RECRAFT ? "Tigela + cogumelo vermelho + cogumelo marrom" : "Cada sopa movida conta uma repetição";
        promptColor = 0x55FFFF;
    }

    private void action(long t) {
        if (cycleStart < 0) cycleStart = t;
        if (!firstAfterOpen && openT >= 0) {
            openToFirst.add((t - openT) / 1e6);
            firstAfterOpen = true;
        }
        if (lastAct >= 0 && t - lastAct < 6000000000L) {
            double iv = (t - lastAct) / 1e6;
            intervals.add(iv);
            timedSteps++;
            if (iv <= diff.scale(1500, 400)) onTime++;
            lastReaction = iv;
        }
        lastAct = t;
    }

    @Override
    public void onSignal(Signal s) {
        long t = tOf(s);
        switch (s.id) {
            case Signals.INV_STATE:
                if (s.down) {
                    openT = t;
                    firstAfterOpen = false;
                    if (mode == Mode.RECRAFT) { prompt = "Pegue os ingredientes"; subPrompt = "Coloque nos espaços de crafting"; }
                } else {
                    if (lastCraftT >= 0 && t - lastCraftT < 4000000000L) lastToClose.add((t - lastCraftT) / 1e6);
                    prompt = mode == Mode.RECRAFT ? "Abra o inventário para o próximo recraft" : "Abra o inventário";
                    subPrompt = "Repetições: " + reps;
                }
                break;
            case Signals.CURSOR_PICK:
                if (mode != Mode.RECRAFT) break;
                picks++;
                action(t);
                break;
            case Signals.GRID_PLACE:
                if (mode != Mode.RECRAFT) break;
                places++;
                action(t);
                prompt = "No crafting: " + s.slot + " ingrediente(s)";
                subPrompt = "Retire a sopa quando aparecer";
                break;
            case Signals.GRID_WRONG:
                if (mode != Mode.RECRAFT) break;
                error();
                cycleErrors++;
                prompt = "Ingrediente errado no crafting!";
                promptColor = 0xFF5555;
                break;
            case Signals.CRAFT_DONE:
                if (mode != Mode.RECRAFT) break;
                action(t);
                if (cycleStart >= 0) cycles.add((t - cycleStart) / 1e6);
                reps++;
                if (cycleErrors == 0) hit(); else miss();
                cycleErrors = 0;
                cycleStart = -1;
                lastCraftT = t;
                prompt = "Recraft " + reps + " concluído";
                subPrompt = "Repita o processo";
                promptColor = 0x55FF55;
                break;
            case Signals.HOTBAR_SOUP:
                if (mode != Mode.ORGANIZE) break;
                action(t);
                reps++;
                hit();
                prompt = "Sopas movidas: " + reps;
                promptColor = 0x55FF55;
                break;
            default:
                break;
        }
    }

    @Override
    protected DoubleList consistencySource() {
        return mode == Mode.RECRAFT && cycles.size() >= 3 ? cycles : intervals;
    }

    @Override
    public double accuracy() {
        return mode == Mode.RECRAFT ? super.accuracy() : Double.NaN;
    }

    @Override
    protected void extra(Map<String, Double> m) {
        if (timedSteps > 0) m.put(Indicators.INPUT_TIMING, 100.0 * onTime / timedSteps);
        if (mode == Mode.RECRAFT && cycles.size() > 0) {
            double avg = cycles.mean();
            m.put(Indicators.AVG_CYCLE, avg);
            // 100 com <= 2 s por recraft, 0 com >= 8 s, menos 10 pontos por erro médio por recraft
            double base = Math.max(0, Math.min(1, (8000.0 - avg) / 6000.0)) * 100.0;
            double pen = 10.0 * errors / Math.max(1, cycles.size());
            m.put(Indicators.RECRAFT, Math.max(0, base - pen));
            if (openToFirst.size() > 0 && lastToClose.size() > 0) {
                m.put(Indicators.KB_MOUSE, (openToFirst.mean() + lastToClose.mean()) / 2.0);
            } else if (openToFirst.size() > 0) {
                m.put(Indicators.KB_MOUSE, openToFirst.mean());
            }
        }
    }
}
