package com.musclememory.utils;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;

public final class Ui {
    private Ui() {}

    /** Texto centralizado em cx com escala. */
    public static void drawCentered(FontRenderer fr, String text, int cx, int y, float scale, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) cx, (float) y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        fr.drawStringWithShadow(text, -fr.getStringWidth(text) / 2f, 0f, 0xFF000000 | color);
        GlStateManager.popMatrix();
    }
}
