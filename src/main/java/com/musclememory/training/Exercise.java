package com.musclememory.training;

import com.musclememory.input.Signal;
import com.musclememory.input.SignalListener;
import com.musclememory.statistics.Indicators;
import com.musclememory.utils.DoubleList;
import com.musclememory.utils.Fmt;
import com.musclememory.utils.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base de todos os exercícios. O relógio do exercício (ns) começa em 0 após a contagem regressiva e
 * não avança durante pausas. Exercícios apenas observam as entradas do jogador.
 */
public abstract class Exercise implements SignalListener {
    public final TrainingConfig cfg;
    protected final Minecraft mc = Minecraft.getMinecraft();
    protected final Difficulty diff;

    public int reps, hits, misses, errors, streak, bestStreak, onTime, timedSteps, stepsOk;
    public final DoubleList reactions = new DoubleList();
    public final DoubleList intervals = new DoubleList();
    public double lastReaction = Double.NaN;
    /** Quando definido (rastreio, controle de distância) substitui hits/(hits+misses). */
    public double accuracyOverride = Double.NaN;

    public String prompt = "";
    public String subPrompt = "";
    public int promptColor = 0xFFFFFF;

    protected Exercise(TrainingConfig cfg) {
        this.cfg = cfg;
        this.diff = cfg.difficulty;
    }

    public String name() { return cfg.info.name; }
    public boolean allowsGui() { return false; }
    public boolean timeBased() { return cfg.info.timeBased; }
    public boolean finished() { return false; }

    public abstract void start(long now);

    public void update(long now) {}

    @Override
    public void onSignal(Signal s) {}

    public void renderWorld(float pt) {}

    public void renderOverlay(ScaledResolution sr, FontRenderer fr) {
        int cx = sr.getScaledWidth() / 2, y = sr.getScaledHeight() / 2 - 62;
        if (!prompt.isEmpty()) Ui.drawCentered(fr, prompt, cx, y, 1.6f, promptColor);
        if (!subPrompt.isEmpty()) Ui.drawCentered(fr, subPrompt, cx, y + 20, 1.0f, 0xCCCCCC);
    }

    protected long tOf(Signal s) { return TrainingManager.get().exTime(s.ns); }

    protected void hit() {
        hits++;
        streak++;
        if (streak > bestStreak) bestStreak = streak;
    }

    protected void miss() {
        misses++;
        streak = 0;
    }

    protected void error() {
        errors++;
        streak = 0;
    }

    public double accuracy() {
        if (Fmt.ok(accuracyOverride)) return accuracyOverride;
        int n = hits + misses;
        return n == 0 ? Double.NaN : 100.0 * hits / n;
    }

    /** Fonte usada no cálculo de consistência (coeficiente de variação). */
    protected DoubleList consistencySource() {
        return reactions.size() >= 3 ? reactions : intervals;
    }

    /** Métricas reais calculadas; as que não puderem ser calculadas simplesmente não aparecem. */
    public final Map<String, Double> metrics() {
        Map<String, Double> m = new LinkedHashMap<String, Double>();
        put(m, Indicators.ACCURACY, accuracy());
        put(m, Indicators.REACTION, reactions.mean());
        put(m, Indicators.BEST_REACTION, reactions.min());
        put(m, Indicators.CONSISTENCY, consistencySource().consistency());
        if (bestStreak > 0) m.put(Indicators.BEST_STREAK, (double) bestStreak);
        put(m, Indicators.AVG_INTERVAL, intervals.mean());
        extra(m);
        return m;
    }

    protected void extra(Map<String, Double> m) {}

    protected static void put(Map<String, Double> m, String key, double v) {
        if (Fmt.ok(v)) m.put(key, v);
    }
}
