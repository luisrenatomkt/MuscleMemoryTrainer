package com.musclememory.events;

import com.musclememory.config.Settings;
import com.musclememory.hud.HudRenderer;
import com.musclememory.storage.DataStore;
import com.musclememory.training.TrainingManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Eventos de renderização do barramento Forge. */
public class ForgeEvents {
    @SubscribeEvent
    public void onWorldLast(RenderWorldLastEvent e) {
        TrainingManager tm = TrainingManager.get();
        if (tm.isActive()) tm.renderWorld(e.partialTicks);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        Settings s = DataStore.get().settings;
        TrainingManager tm = TrainingManager.get();
        // Prompts/estímulos do exercício fazem parte do treino e aparecem mesmo com o HUD desligado.
        if (tm.isActive() && mc.currentScreen == null) tm.renderOverlay(mc, new ScaledResolution(mc));
        if (s.hudEnabled) {
            HudRenderer.Data d = HudRenderer.build(false);
            HudRenderer.draw(mc, d, s);
        }
    }
}
