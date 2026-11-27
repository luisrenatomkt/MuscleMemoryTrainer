package com.musclememory.events;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

/** Teclas configuráveis (aparecem em Controles > Muscle Memory Trainer). */
public final class Keys {
    private static final String CAT = "Muscle Memory Trainer";

    public static KeyBinding menu, toggleMenu, toggleHud, pause, stop, match, repeat;

    private Keys() {}

    private static KeyBinding reg(String desc, int key) {
        KeyBinding kb = new KeyBinding(desc, key, CAT);
        ClientRegistry.registerKeyBinding(kb);
        return kb;
    }

    public static void register() {
        menu = reg("Abrir menu", Keyboard.KEY_RSHIFT);
        toggleMenu = reg("Ativar/desativar menu", Keyboard.KEY_NONE);
        toggleHud = reg("Ativar/desativar HUD", Keyboard.KEY_NONE);
        pause = reg("Pausar/retomar exercício", Keyboard.KEY_HOME);
        stop = reg("Encerrar exercício", Keyboard.KEY_END);
        match = reg("Iniciar/parar Match Mode", Keyboard.KEY_NONE);
        repeat = reg("Repetir último exercício", Keyboard.KEY_NONE);
    }
}
