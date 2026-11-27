package com.musclememory.sessions;

import com.musclememory.statistics.Session;
import com.musclememory.training.Exercise;
import com.musclememory.training.TrainingConfig;

import java.util.UUID;

/** Constrói a Session real a partir de um exercício concluído. */
public final class SessionRecorder {
    private SessionRecorder() {}

    public static Session from(Exercise ex, TrainingConfig cfg, double durationSec) {
        Session s = new Session();
        s.id = UUID.randomUUID().toString();
        s.timestamp = System.currentTimeMillis();
        s.module = cfg.info.module.name();
        s.exercise = cfg.info.name;
        s.difficulty = cfg.difficulty.ordinal();
        s.objective = cfg.objective.label;
        s.reps = ex.reps;
        s.errors = ex.errors;
        s.durationSec = durationSec;
        s.metrics.putAll(ex.metrics());
        return s;
    }
}
