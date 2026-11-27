package com.musclememory.statistics;

import java.util.LinkedHashMap;
import java.util.Map;

/** Resultado real de uma sessão de treino ou partida. Só contém métricas efetivamente calculadas. */
public class Session {
    public String id;
    public long timestamp;
    public String module;      // nome do enum TrainingModule
    public String exercise;
    public int difficulty;     // 0-4, ou -1 quando não se aplica (Match Mode)
    public String objective;
    public int reps;
    public int errors;
    public double durationSec;
    public Map<String, Double> metrics = new LinkedHashMap<String, Double>();

    public double metric(String key) {
        Double d = metrics == null ? null : metrics.get(key);
        return d == null ? Double.NaN : d;
    }
}
