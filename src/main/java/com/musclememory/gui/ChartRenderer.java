package com.musclememory.gui;

import com.musclememory.statistics.Indicators;
import com.musclememory.utils.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

/** Gráfico de linhas simples (evolução de um indicador ao longo das sessões). */
final class ChartRenderer {
    private ChartRenderer() {}

    static void draw(Minecraft mc, int x, int y, int w, int h, double[] v, String key) {
        Gui.drawRect(x, y, x + w, y + h, 0xAA000000);
        Gui.drawRect(x, y, x + w, y + 1, 0xFF555555);
        Gui.drawRect(x, y + h - 1, x + w, y + h, 0xFF555555);
        Gui.drawRect(x, y, x + 1, y + h, 0xFF555555);
        if (v.length == 0) {
            mc.fontRendererObj.drawStringWithShadow("Sem dados para este indicador no período.", x + 8, y + h / 2 - 4, 0xAAAAAA);
            return;
        }
        double min = v[0], max = v[0];
        for (double d : v) { if (d < min) min = d; if (d > max) max = d; }
        if (max - min < 1e-6) { max += 1; min -= 1; }
        int px = x + 38, pw = w - 46, py = y + 10, ph = h - 20;
        mc.fontRendererObj.drawStringWithShadow(Indicators.format(key, max), x + 3, py - 4, 0xCCCCCC);
        mc.fontRendererObj.drawStringWithShadow(Indicators.format(key, min), x + 3, py + ph - 4, 0xCCCCCC);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.color(0.35f, 0.9f, 0.45f, 1f);
        GL11.glLineWidth(2f);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (int i = 0; i < v.length; i++) {
            double fx = v.length == 1 ? 0.5 : i / (double) (v.length - 1);
            GL11.glVertex2d(px + fx * pw, py + ph - (v[i] - min) / (max - min) * ph);
        }
        GL11.glEnd();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        for (int i = 0; i < v.length; i++) {
            double fx = v.length == 1 ? 0.5 : i / (double) (v.length - 1);
            int cx = (int) (px + fx * pw), cy = (int) (py + ph - (v[i] - min) / (max - min) * ph);
            Gui.drawRect(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);
        }
        mc.fontRendererObj.drawStringWithShadow(v.length + " sessões  |  média " + Indicators.format(key, mean(v)),
                px, y + h - 9, 0xAAAAAA);
    }

    private static double mean(double[] v) {
        double s = 0;
        for (double d : v) s += d;
        return v.length == 0 ? Double.NaN : s / v.length;
    }

    static String nf(double v) { return Fmt.f(v, 1); }
}
