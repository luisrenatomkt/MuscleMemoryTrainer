package com.musclememory.training;

import java.util.function.Function;

public final class ExerciseInfo {
    public final String id;
    public final TrainingModule module;
    public final String name;
    public final String description;
    /** Exercícios contínuos (rastreio, controle de distância) sempre terminam por tempo. */
    public final boolean timeBased;
    public final Function<TrainingConfig, Exercise> factory;

    public ExerciseInfo(String id, TrainingModule module, String name, String description, boolean timeBased,
                        Function<TrainingConfig, Exercise> factory) {
        this.id = id;
        this.module = module;
        this.name = name;
        this.description = description;
        this.timeBased = timeBased;
        this.factory = factory;
    }
}
