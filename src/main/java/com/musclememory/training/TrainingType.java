package com.musclememory.training;

public enum TrainingType {
    REPS("Por repetições"), TIME("Por tempo"), FREE("Livre (até encerrar)");

    public final String label;

    TrainingType(String label) { this.label = label; }

    public static TrainingType of(int i) {
        return values()[Math.max(0, Math.min(values().length - 1, i))];
    }
}
