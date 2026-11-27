package com.musclememory.events;

import com.musclememory.analysis.MatchAnalyzer;
import com.musclememory.config.Settings;
import com.musclememory.gui.MenuScreen;
import com.musclememory.input.InputManager;
import com.musclememory.storage.DataStore;
import com.musclememory.training.TrainingManager;
import com.musclememory.utils.Chat;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Eventos do barramento FML (ticks). O processamento é leve e nulo quando não há atividade. */
public class FmlEvents {
    /** Pedido para abrir o menu no próximo tick (ex.: vindo de comando de chat). */
    public static volatile boolean pendingMenu;

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        InputManager.get().frame(e.renderTickTime);
        TrainingManager.get().frame();
        MatchAnalyzer.get().frame();
    }

    public static void openMenu() {
        Settings s = DataStore.get().settings;
        if (!s.menuEnabled) {
            Chat.send("O menu está desativado. Use a tecla \"Ativar/desativar menu\" ou /mmt menu on.");
            return;
        }
        Minecraft.getMinecraft().displayGuiScreen(new MenuScreen());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        Settings s = DataStore.get().settings;
        if (pendingMenu) {
            pendingMenu = false;
            if (mc.currentScreen == null) openMenu();
        }
        if (mc.thePlayer == null) return;
        while (Keys.menu.isPressed()) { if (mc.currentScreen == null) openMenu(); }
        while (Keys.toggleMenu.isPressed()) {
            s.menuEnabled = !s.menuEnabled;
            DataStore.get().saveSettings();
            Chat.send("Menu " + (s.menuEnabled ? "ativado" : "desativado") + ".");
        }
        while (Keys.toggleHud.isPressed()) {
            s.hudEnabled = !s.hudEnabled;
            DataStore.get().saveSettings();
            Chat.send("HUD " + (s.hudEnabled ? "ativado" : "desativado") + ".");
        }
        while (Keys.pause.isPressed()) TrainingManager.get().togglePause();
        while (Keys.stop.isPressed()) TrainingManager.get().stop();
        while (Keys.match.isPressed()) MatchAnalyzer.get().toggle();
        while (Keys.repeat.isPressed()) TrainingManager.get().repeatLast();
    }
}
