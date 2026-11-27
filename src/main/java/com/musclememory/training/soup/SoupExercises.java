package com.musclememory.training.soup;

import com.musclememory.config.Settings;
import com.musclememory.input.Signals;
import com.musclememory.storage.DataStore;
import com.musclememory.training.Exercise;
import com.musclememory.training.SequenceExercise;
import com.musclememory.training.SequenceExercise.Step;
import com.musclememory.training.TrainingConfig;

import java.util.ArrayList;
import java.util.List;

/** Exercícios de Soup Memory. Os slots da espada/sopa vêm das configurações (hotbar do próprio jogador). */
public final class SoupExercises {
    private SoupExercises() {}

    private static final int[] SLOT_USE = {Signals.SLOT, Signals.USE};
    private static final int[] SLOT_ONLY = {Signals.SLOT};
    private static final int[] NONE = {};

    private static String slotLabel(String what, int slot) {
        return what + " [slot " + (slot + 1) + "]";
    }

    /** Troca espada -> sopa -> espada. */
    public static Exercise swap(TrainingConfig c) {
        Settings s = DataStore.get().settings;
        return new SequenceExercise(c, new Step[]{
                SequenceExercise.slot(s.soupSlot, slotLabel("Selecione a sopa", s.soupSlot)),
                SequenceExercise.slot(s.swordSlot, slotLabel("Volte à espada", s.swordSlot))},
                new int[]{}, false, SLOT_ONLY, NONE);
    }

    /** Troca, uso da sopa (botão direito) e retorno à espada. */
    public static Exercise use(TrainingConfig c) {
        Settings s = DataStore.get().settings;
        return new SequenceExercise(c, new Step[]{
                SequenceExercise.slot(s.soupSlot, slotLabel("Selecione a sopa", s.soupSlot)),
                SequenceExercise.use("Use a sopa (clique direito)"),
                SequenceExercise.slot(s.swordSlot, slotLabel("Volte à espada", s.swordSlot))},
                new int[]{}, false, SLOT_USE, NONE);
    }

    /** Sequência SoupPvP com 3 sopas em slots consecutivos. */
    public static Exercise multi(TrainingConfig c) {
        Settings s = DataStore.get().settings;
        List<Step> st = new ArrayList<Step>();
        for (int i = 0; i < 3; i++) {
            int slot = Math.min(8, s.soupSlot + i);
            st.add(SequenceExercise.slot(slot, slotLabel("Sopa " + (i + 1) + "/3", slot)));
            st.add(SequenceExercise.use("Use a sopa " + (i + 1) + "/3"));
        }
        st.add(SequenceExercise.slot(s.swordSlot, slotLabel("Volte à espada", s.swordSlot)));
        return new SequenceExercise(c, st.toArray(new Step[0]), new int[]{}, false, SLOT_USE, NONE);
    }

    public static Exercise recovery(TrainingConfig c) {
        return new SoupRecoveryExercise(c);
    }

    public static Exercise recraft(TrainingConfig c) {
        return new InventoryExercise(c, InventoryExercise.Mode.RECRAFT);
    }

    public static Exercise organize(TrainingConfig c) {
        return new InventoryExercise(c, InventoryExercise.Mode.ORGANIZE);
    }
}
