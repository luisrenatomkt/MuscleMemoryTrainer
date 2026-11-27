package com.musclememory.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

/** Identificadores dos sinais observados. Ids 0-8 correspondem às teclas/botões do jogo. */
public final class Signals {
    public static final int FORWARD = 0, BACK = 1, LEFT = 2, RIGHT = 3, JUMP = 4, SNEAK = 5,
            SPRINT = 6, ATTACK = 7, USE = 8;
    public static final int BOUND = 9;
    public static final int SLOT = 10;        // troca de slot da hotbar (campo slot = 0-8)
    public static final int SPRINTING = 11;   // estado de corrida do jogador
    public static final int INV_STATE = 20;   // down = inventário aberto, up = fechado
    public static final int CURSOR_PICK = 21; // pegou item com o cursor (slot 1 = ingrediente válido)
    public static final int GRID_PLACE = 22;  // item colocado no crafting (slot = total na grade)
    public static final int GRID_WRONG = 23;  // item inválido colocado no crafting
    public static final int CRAFT_DONE = 24;  // sopa retirada do resultado
    public static final int HOTBAR_SOUP = 25; // sopa nova na hotbar
    public static final int COUNT = 32;

    private Signals() {}

    public static KeyBinding binding(int id) {
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        switch (id) {
            case FORWARD: return g.keyBindForward;
            case BACK: return g.keyBindBack;
            case LEFT: return g.keyBindLeft;
            case RIGHT: return g.keyBindRight;
            case JUMP: return g.keyBindJump;
            case SNEAK: return g.keyBindSneak;
            case SPRINT: return g.keyBindSprint;
            case ATTACK: return g.keyBindAttack;
            case USE: return g.keyBindUseItem;
            default: return null;
        }
    }

    public static String name(int id) {
        KeyBinding kb = binding(id);
        if (kb == null) return "?";
        int c = kb.getKeyCode();
        if (c == -100) return "Clique Esq.";
        if (c == -99) return "Clique Dir.";
        if (c < 0) return "Mouse " + (c + 101);
        String n = Keyboard.getKeyName(c);
        return n == null ? "?" : n;
    }
}
