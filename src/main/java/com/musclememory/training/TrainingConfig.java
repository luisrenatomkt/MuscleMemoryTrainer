package com.musclememory.training;

public final class TrainingConfig {
    public final ExerciseInfo info;
    public final Difficulty difficulty;
    public final int reps;
    public final int durationSec;
    public final Objective objective;
    public final TrainingType type;

    public TrainingConfig(ExerciseInfo info, Difficulty difficulty, int reps, int durationSec,
                          Objective objective, TrainingType type) {
        this.info = info;
        this.difficulty = difficulty;
        this.reps = reps;
        this.durationSec = durationSec;
        this.objective = objective;
        this.type = type;
    }
}
