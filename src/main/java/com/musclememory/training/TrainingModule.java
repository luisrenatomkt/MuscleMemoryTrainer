package com.musclememory.training;

public enum TrainingModule {
    MOVEMENT("Movement Memory"),
    AIM("Aim Memory"),
    SOUP("Soup Memory"),
    COMBAT("Combat Memory"),
    REFLEX("Reflex Training"),
    MATCH("Match Analysis");

    public final String label;

    TrainingModule(String label) { this.label = label; }

    public static TrainingModule of(String name) {
        for (TrainingModule m : values()) if (m.name().equals(name)) return m;
        return null;
    }
}
