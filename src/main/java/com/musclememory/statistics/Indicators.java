package com.musclememory.statistics;

import com.musclememory.utils.Fmt;

import java.util.HashMap;
import java.util.Map;

/** Definição dos indicadores (nome, unidade, sentido de melhora) e das métricas extras. */
public final class Indicators {
    public static final String ACCURACY = "accuracy";
    public static final String REACTION = "reactionMs";
    public static final String CONSISTENCY = "consistency";
    public static final String MOVEMENT = "movementControl";
    public static final String AIM_STABILITY = "aimStability";
    public static final String INPUT_TIMING = "inputTiming";
    public static final String RECRAFT = "recraftPerformance";
    public static final String COMBAT = "combatExecution";

    public static final String BEST_STREAK = "bestStreak";
    public static final String BEST_REACTION = "bestReactionMs";
    public static final String AVG_INTERVAL = "avgIntervalMs";
    public static final String PATH = "pathDeg";
    public static final String REVERSALS = "reversals";
    public static final String LOCATE = "locateMs";
    public static final String AVG_CYCLE = "avgCycleMs";
    public static final String KB_MOUSE = "keyboardMouseMs";
    public static final String AVG_CPS = "avgCps";
    public static final String PEAK_CPS = "peakCps";
    public static final String ERRORS = "errorCount";

    /** Os 8 indicadores principais, na ordem de exibição. */
    public static final String[] MAIN = {ACCURACY, REACTION, CONSISTENCY, MOVEMENT, AIM_STABILITY,
            INPUT_TIMING, RECRAFT, COMBAT};

    /** Chaves para as quais se mantêm recordes pessoais. */
    public static final String[] RECORD_KEYS = {ACCURACY, REACTION, CONSISTENCY, MOVEMENT, AIM_STABILITY,
            INPUT_TIMING, RECRAFT, COMBAT, BEST_STREAK, BEST_REACTION};

    private static final Map<String, String[]> INFO = new HashMap<String, String[]>();

    private static void d(String key, String label, String unit, boolean lowerBetter) {
        INFO.put(key, new String[]{label, unit, lowerBetter ? "1" : "0"});
    }

    static {
        d(ACCURACY, "Accuracy (precisão)", "%", false);
        d(REACTION, "Reaction Time (reação)", "ms", true);
        d(CONSISTENCY, "Consistency (consistência)", "%", false);
        d(MOVEMENT, "Movement Control", "%", false);
        d(AIM_STABILITY, "Aim Stability", "%", false);
        d(INPUT_TIMING, "Input Timing", "%", false);
        d(RECRAFT, "Recraft Performance", "%", false);
        d(COMBAT, "Combat Execution", "%", false);
        d(BEST_STREAK, "Melhor sequência", "", false);
        d(BEST_REACTION, "Melhor reação", "ms", true);
        d(AVG_INTERVAL, "Intervalo médio entre ações", "ms", true);
        d(PATH, "Distância percorrida pela mira", "°", true);
        d(REVERSALS, "Movimentos excessivos (reversões)", "", true);
        d(LOCATE, "Tempo para localizar o alvo", "ms", true);
        d(AVG_CYCLE, "Tempo médio por recraft", "ms", true);
        d(KB_MOUSE, "Coordenação teclado/mouse", "ms", true);
        d(AVG_CPS, "CPS médio", "", false);
        d(PEAK_CPS, "CPS de pico", "", false);
        d(ERRORS, "Erros", "", true);
    }

    private Indicators() {}

    public static String label(String key) {
        String[] i = INFO.get(key);
        return i == null ? key : i[0];
    }

    public static String unit(String key) {
        String[] i = INFO.get(key);
        return i == null ? "" : i[1];
    }

    public static boolean lowerIsBetter(String key) {
        String[] i = INFO.get(key);
        return i != null && "1".equals(i[2]);
    }

    public static String format(String key, double v) {
        if (!Fmt.ok(v)) return Fmt.NA;
        String u = unit(key);
        if ("%".equals(u)) return Fmt.f(v, 1) + "%";
        if ("ms".equals(u)) return Fmt.f(v, 0) + " ms";
        if ("°".equals(u)) return Fmt.f(v, 0) + "°";
        return Fmt.f(v, v == Math.rint(v) ? 0 : 1);
    }
}
