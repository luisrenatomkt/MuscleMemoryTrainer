package com.musclememory.gui;

import com.musclememory.config.Settings;
import com.musclememory.hud.HudRenderer;
import com.musclememory.storage.DataStore;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;

import java.io.IOException;
import java.util.Locale;

/** Editor do HUD: arraste para mover; botões para tamanho, transparência e posições predefinidas. */
public class HudEditorScreen extends GuiScreen {
    private final GuiScreen parent;
    private boolean dragging;
    private int offX, offY;

    public HudEditorScreen(GuiScreen parent) { this.parent = parent; }

    @Override
    public void initGui() {
        buttonList.clear();
        int cx = width / 2;
        int y = height - 52;
        buttonList.add(new GuiButton(1, cx - 154, y, 70, 20, "Tamanho -"));
        buttonList.add(new GuiButton(2, cx - 80, y, 70, 20, "Tamanho +"));
        buttonList.add(new GuiButton(3, cx - 4, y, 70, 20, "Opac. -"));
        buttonList.add(new GuiButton(4, cx + 70, y, 70, 20, "Opac. +"));
        buttonList.add(new GuiButton(5, cx - 154, y + 24, 100, 20, "Canto sup. esq."));
        buttonList.add(new GuiButton(6, cx - 50, y + 24, 100, 20, "Canto sup. dir."));
        buttonList.add(new GuiButton(7, cx + 54, y + 24, 100, 20, "Concluir"));
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        Settings s = DataStore.get().settings;
        switch (b.id) {
            case 1: s.hudScale = Math.max(0.5f, s.hudScale - 0.1f); break;
            case 2: s.hudScale = Math.min(3.0f, s.hudScale + 0.1f); break;
            case 3: s.hudAlpha = Math.max(0.05f, s.hudAlpha - 0.1f); break;
            case 4: s.hudAlpha = Math.min(1.0f, s.hudAlpha + 0.1f); break;
            case 5: s.hudX = 6; s.hudY = 6; break;
            case 6: {
                HudRenderer.Data d = HudRenderer.build(true);
                int w = HudRenderer.bounds(fontRendererObj, d, s)[2];
                s.hudX = new ScaledResolution(mc).getScaledWidth() - w - 6;
                s.hudY = 6;
                break;
            }
            default:
                DataStore.get().saveSettings();
                mc.displayGuiScreen(parent);
                return;
        }
        DataStore.get().saveSettings();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        Settings s = DataStore.get().settings;
        HudRenderer.Data d = HudRenderer.build(true);
        HudRenderer.draw(mc, d, s);
        drawCenteredString(fontRendererObj, "Arraste o HUD para mover  |  Tamanho " + String.format(Locale.ROOT, "%.1f", s.hudScale)
                + "  Opacidade " + String.format(Locale.ROOT, "%.0f%%", s.hudAlpha * 100), width / 2, height - 70, 0xFFFFFF);
        super.drawScreen(mx, my, pt);
    }

    @Override
    protected void mouseClicked(int mx, int my, int btn) throws IOException {
        super.mouseClicked(mx, my, btn);
        if (btn != 0) return;
        Settings s = DataStore.get().settings;
        int[] b = HudRenderer.bounds(fontRendererObj, HudRenderer.build(true), s);
        if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
            dragging = true;
            offX = mx - s.hudX;
            offY = my - s.hudY;
        }
    }

    @Override
    protected void mouseClickMove(int mx, int my, int btn, long t) {
        if (!dragging) return;
        Settings s = DataStore.get().settings;
        s.hudX = Math.max(0, Math.min(width - 20, mx - offX));
        s.hudY = Math.max(0, Math.min(height - 20, my - offY));
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        if (dragging) {
            dragging = false;
            DataStore.get().saveSettings();
        }
        super.mouseReleased(mx, my, state);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
