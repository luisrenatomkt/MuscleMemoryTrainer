package com.musclememory.training;

public enum Difficulty {
    BEGINNER("Iniciante"), BASIC("Básico"), INTERMEDIATE("Intermediário"), ADVANCED("Avançado"), EXPERT("Especialista");

    public final String label;

    Difficulty(String label) { this.label = label; }

    /** Interpola linearmente entre o valor do nível mais fácil e o do mais difícil. */
    public double scale(double easy, double hard) {
        return easy + (hard - easy) * ordinal() / 4.0;
    }

    public static Difficulty of(int i) {
        return values()[Math.max(0, Math.min(values().length - 1, i))];
    }
}
