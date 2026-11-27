package com.musclememory.training.movement;

import com.musclememory.input.Signals;
import com.musclememory.training.Exercise;
import com.musclememory.training.SequenceExercise;
import com.musclememory.training.SequenceExercise.Step;
import com.musclememory.training.TrainingConfig;

/** Exercícios de Movement Memory baseados em sequências de teclas executadas manualmente. */
public final class MovementExercises {
    private MovementExercises() {}

    private static final int F = Signals.FORWARD, B = Signals.BACK, L = Signals.LEFT, R = Signals.RIGHT,
            SP = Signals.SPRINT;

    private static Exercise seq(TrainingConfig c, int[] start, int[] watch, Step... steps) {
        return new SequenceExercise(c, steps, start, false, watch, watch);
    }

    /** W-Tap: com W pressionado, solte e pressione W novamente. */
    public static Exercise wTap(TrainingConfig c) {
        return seq(c, new int[]{F}, new int[]{F}, SequenceExercise.up(F), SequenceExercise.down(F));
    }

    /** S-Tap: com W pressionado, solte W, toque S e volte para W. */
    public static Exercise sTap(TrainingConfig c) {
        return seq(c, new int[]{F}, new int[]{F, B},
                SequenceExercise.up(F), SequenceExercise.down(B), SequenceExercise.up(B), SequenceExercise.down(F));
    }

    /** A/D Strafing alternado. */
    public static Exercise strafe(TrainingConfig c) {
        return seq(c, new int[]{}, new int[]{L, R},
                SequenceExercise.down(L), SequenceExercise.up(L), SequenceExercise.down(R), SequenceExercise.up(R));
    }

    /** W+A: combinação de frente e esquerda. */
    public static Exercise wa(TrainingConfig c) {
        return seq(c, new int[]{}, new int[]{F, L},
                SequenceExercise.down(F), SequenceExercise.down(L), SequenceExercise.up(L), SequenceExercise.up(F));
    }

    /** W+D: combinação de frente e direita. */
    public static Exercise wd(TrainingConfig c) {
        return seq(c, new int[]{}, new int[]{F, R},
                SequenceExercise.down(F), SequenceExercise.down(R), SequenceExercise.up(R), SequenceExercise.up(F));
    }

    /** Troca de direção lateral com A pressionado. */
    public static Exercise directionSwitch(TrainingConfig c) {
        return seq(c, new int[]{L}, new int[]{L, R},
                SequenceExercise.up(L), SequenceExercise.down(R), SequenceExercise.up(R), SequenceExercise.down(L));
    }

    /** Controle de sprint com a tecla de sprint e W. */
    public static Exercise sprintControl(TrainingConfig c) {
        return seq(c, new int[]{F}, new int[]{F, SP},
                SequenceExercise.down(SP), SequenceExercise.up(F), SequenceExercise.down(F), SequenceExercise.up(SP));
    }
}
