package com.musclememory.training;

import com.musclememory.statistics.Indicators;

public enum Objective {
    ACCURACY("Precisão", Indicators.ACCURACY),
    SPEED("Velocidade", Indicators.REACTION),
    CONSISTENCY("Consistência", Indicators.CONSISTENCY);

    public final String label;
    public final String indicator;

    Objective(String label, String indicator) {
        this.label = label;
        this.indicator = indicator;
    }

    public static Objective of(int i) {
        return values()[Math.max(0, Math.min(values().length - 1, i))];
    }
}
