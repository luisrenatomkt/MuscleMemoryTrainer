package com.musclememory.training.soup;

import com.musclememory.config.Settings;
import com.musclememory.input.Signals;
import com.musclememory.storage.DataStore;
import com.musclememory.training.SequenceExercise;
import com.musclememory.training.TrainingConfig;
import com.musclememory.utils.Ui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;

import java.util.Locale;

/**
 * Recuperação de vida SIMULADA: a vida exibida é virtual (somente HUD de treino). Ao aparecer o dano,
 * o jogador deve trocar para a sopa, usá-la o número necessário de vezes e voltar à espada.
 */
public class SoupRecoveryExercise extends SequenceExercise {
    private double hp = 20, pendingHp = 20;

    public SoupRecoveryExercise(TrainingConfig cfg) {
        super(cfg, null, new int[]{}, true, new int[]{Signals.SLOT, Signals.USE}, new int[]{});
    }

    @Override
    protected Step[] buildRep() {
        Settings s = DataStore.get().settings;
        pendingHp = 2 + rnd.nextInt(11);
        int n = (int) Math.ceil((20 - pendingHp) / 7.0);
        Step[] st = new Step[n * 2 + 1];
        for (int i = 0; i < n; i++) {
            int slot = Math.min(8, s.soupSlot + i);
            st[i * 2] = slot(slot, "Selecione a sopa [slot " + (slot + 1) + "]");
            st[i * 2 + 1] = use("Use a sopa (" + (i + 1) + "/" + n + ")");
        }
        st[n * 2] = slot(s.swordSlot, "Volte à espada [slot " + (s.swordSlot + 1) + "]");
        return st;
    }

    @Override
    protected void onCue(long now) {
        hp = pendingHp;
    }

    @Override
    protected void onStepDone(Step s, long t) {
        if (s.id == Signals.USE) hp = Math.min(20, hp + 7);
        if (s.id == Signals.SLOT && s.slot == DataStore.get().settings.swordSlot) hp = 20;
    }

    @Override
    public void renderOverlay(ScaledResolution sr, FontRenderer fr) {
        super.renderOverlay(sr, fr);
        int color = hp < 8 ? 0xFF5555 : (hp < 14 ? 0xFFFF55 : 0x55FF55);
        Ui.drawCentered(fr, String.format(Locale.ROOT, "VIDA SIMULADA: %.1f / 10.0 \u2764", hp / 2.0),
                sr.getScaledWidth() / 2, sr.getScaledHeight() / 2 - 92, 1.3f, color);
    }
}
