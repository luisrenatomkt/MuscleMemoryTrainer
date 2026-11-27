package com.musclememory.hud;

import com.musclememory.analysis.MatchAnalyzer;
import com.musclememory.config.Settings;
import com.musclememory.storage.DataStore;
import com.musclememory.training.Exercise;
import com.musclememory.training.TrainingManager;
import com.musclememory.training.TrainingType;
import com.musclememory.utils.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** HUD configurável (posição, escala, transparência e linhas exibidas). Independente do menu. */
public final class HudRenderer {
    private HudRenderer() {}

    public static final class Data {
        public final List<String> lines = new ArrayList<String>();
        public double progress = -1;
    }

    public static Data build(boolean sample) {
        Settings s = DataStore.get().settings;
        Data d = new Data();
        if (sample) {
            if (s.showExercise) { d.lines.add("\u00a76Exemplo de exercício \u00a77(Básico)"); d.lines.add("Objetivo: Precisão"); }
            if (s.showTime) d.lines.add("Tempo: 0:42 / 1:00");
            if (s.showReps) d.lines.add("Repetições: 12/20");
            if (s.showAccuracy) d.lines.add("Precisão: 85.0%");
            if (s.showReaction) d.lines.add("Reação: 312 ms (média 340 ms)");
            if (s.showStreak) d.lines.add("Sequência: 4 (melhor 7)");
            if (s.showProgress) d.progress = 0.6;
            return d;
        }
        TrainingManager tm = TrainingManager.get();
        Exercise ex = tm.ex;
        if (ex != null) {
            if (s.showExercise) {
                d.lines.add("\u00a76" + ex.name() + " \u00a77(" + tm.cfg.difficulty.label + ")");
                d.lines.add("Objetivo: " + tm.cfg.objective.label);
            }
            if (s.showTime) {
                String t = "Tempo: " + Fmt.dur(tm.elapsedSec);
                if (tm.cfg.type == TrainingType.TIME || (ex.timeBased() && tm.cfg.type != TrainingType.FREE)) {
                    t += " / " + Fmt.dur(tm.cfg.durationSec);
                }
                d.lines.add(t);
            }
            if (s.showReps) {
                boolean byReps = tm.cfg.type == TrainingType.REPS && !ex.timeBased();
                d.lines.add("Repetições: " + ex.reps + (byReps ? "/" + tm.cfg.reps : "") + "  Erros: " + ex.errors);
            }
            if (s.showAccuracy) d.lines.add("Precisão: " + Fmt.pct(ex.accuracy()));
            if (s.showReaction) {
                d.lines.add("Reação: " + Fmt.ms(ex.lastReaction) + " (média " + Fmt.ms(ex.reactions.mean()) + ")");
            }
            if (s.showStreak) d.lines.add("Sequência: " + ex.streak + " (melhor " + ex.bestStreak + ")");
            if (s.showProgress && tm.cfg.type != TrainingType.FREE) d.progress = tm.progress();
            return d;
        }
        MatchAnalyzer ma = MatchAnalyzer.get();
        if (ma.active) {
            d.lines.add("\u00a76Match Mode \u00a77" + Fmt.dur(ma.seconds()));
            List<String> l = ma.lines();
            if (l.size() > 1) d.lines.add(l.get(0));
            if (l.size() > 2) d.lines.add(l.get(1));
        }
        return d;
    }

    private static int width(FontRenderer fr, Data d) {
        int w = 90;
        for (String l : d.lines) w = Math.max(w, fr.getStringWidth(l));
        return w + 8;
    }

    private static int height(Data d) {
        return d.lines.size() * 10 + 4 + (d.progress >= 0 ? 8 : 0);
    }

    /** Retângulo {x, y, w, h} do HUD em coordenadas escaladas da tela (já com a escala do HUD). */
    public static int[] bounds(FontRenderer fr, Data d, Settings s) {
        return new int[]{s.hudX, s.hudY, (int) (width(fr, d) * s.hudScale), (int) (height(d) * s.hudScale)};
    }

    public static void draw(Minecraft mc, Data d, Settings s) {
        if (d.lines.isEmpty() && d.progress < 0) return;
        FontRenderer fr = mc.fontRendererObj;
        int w = width(fr, d), h = height(d);
        int a = Math.max(0, Math.min(255, (int) (s.hudAlpha * 255)));
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) s.hudX, (float) s.hudY, 0f);
        GlStateManager.scale(s.hudScale, s.hudScale, 1f);
        Gui.drawRect(0, 0, w, h, (a << 24) | 0x101010);
        int y = 3;
        for (String l : d.lines) {
            fr.drawStringWithShadow(l, 4, y, 0xFFFFFF);
            y += 10;
        }
        if (d.progress >= 0) {
            Gui.drawRect(4, y + 1, w - 4, y + 6, 0xFF303030);
            int fill = 4 + (int) ((w - 8) * Math.max(0, Math.min(1, d.progress)));
            Gui.drawRect(4, y + 1, fill, y + 6, 0xFF55CC55);
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static String formatPos(Settings s) {
        return String.format(Locale.ROOT, "%d, %d", s.hudX, s.hudY);
    }
}
