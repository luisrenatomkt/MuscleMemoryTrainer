package com.musclememory.input;

import com.musclememory.utils.AimMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Captura central de entradas físicas. Somente lê o estado bruto (Keyboard.isKeyDown / Mouse.isButtonDown)
 * a cada frame: não consome eventos, não bloqueia, não simula e não altera controles.
 */
public final class InputManager {
    private static final InputManager I = new InputManager();

    public static InputManager get() { return I; }

    private final List<SignalListener> listeners = new CopyOnWriteArrayList<SignalListener>();
    private final boolean[] held = new boolean[Signals.COUNT];
    private final boolean[] hotPrev = new boolean[9];
    private final InventoryObserver inv = new InventoryObserver(this);

    /** Variação de mira (graus) neste frame, calculada a partir da rotação do jogador. */
    public float dYaw, dPitch;
    public float partial;

    private float lastYaw, lastPitch;
    private boolean haveRot, synced;
    private int lastSlot = -1, pendSlot = -1;
    private long pendUntil;

    private InputManager() {}

    public void addListener(SignalListener l) { if (!listeners.contains(l)) listeners.add(l); }
    public void removeListener(SignalListener l) { listeners.remove(l); }

    public boolean isHeld(int id) { return id >= 0 && id < Signals.COUNT && held[id]; }

    public boolean hasListeners() { return !listeners.isEmpty(); }

    void emit(Signal s) {
        for (SignalListener l : listeners) l.onSignal(s);
    }

    private static boolean isDown(KeyBinding kb) {
        if (kb == null) return false;
        int c = kb.getKeyCode();
        if (c == 0) return false;
        if (c < 0) {
            int b = c + 100;
            return b >= 0 && b < Mouse.getButtonCount() && Mouse.isButtonDown(b);
        }
        return c < Keyboard.getKeyCount() && Keyboard.isKeyDown(c);
    }

    /** Chamado uma vez por frame (fim do render tick). */
    public void frame(float pt) {
        partial = pt;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || mc.theWorld == null) {
            synced = false;
            haveRot = false;
            lastSlot = -1;
            dYaw = 0;
            dPitch = 0;
            return;
        }
        long ns = System.nanoTime();
        boolean screen = mc.currentScreen != null;

        if (!screen && haveRot) {
            float dy = AimMath.wrap(p.rotationYaw - lastYaw);
            float dp = p.rotationPitch - lastPitch;
            if (Math.abs(dy) > 120f || Math.abs(dp) > 120f) { dy = 0; dp = 0; }
            dYaw = dy;
            dPitch = dp;
        } else {
            dYaw = 0;
            dPitch = 0;
        }
        lastYaw = p.rotationYaw;
        lastPitch = p.rotationPitch;
        haveRot = true;

        if (hasListeners()) {
            for (int id = 0; id < Signals.BOUND; id++) {
                boolean d = isDown(Signals.binding(id));
                if (synced && !screen && d != held[id]) emit(new Signal(ns, id, d, -1));
                held[id] = d;
            }

            KeyBinding[] hb = mc.gameSettings.keyBindsHotbar;
            for (int i = 0; i < 9; i++) {
                boolean d = isDown(hb[i]);
                if (synced && !screen && d && !hotPrev[i]) {
                    emit(new Signal(ns, Signals.SLOT, true, i));
                    pendSlot = i;
                    pendUntil = ns + 250000000L;
                }
                hotPrev[i] = d;
            }

            int cs = p.inventory.currentItem;
            if (synced && !screen && lastSlot != -1 && cs != lastSlot) {
                if (!(pendSlot == cs && ns < pendUntil)) emit(new Signal(ns, Signals.SLOT, true, cs));
            }
            lastSlot = cs;

            boolean sp = p.isSprinting();
            if (synced && !screen && sp != held[Signals.SPRINTING]) emit(new Signal(ns, Signals.SPRINTING, sp, -1));
            held[Signals.SPRINTING] = sp;

            inv.frame(ns);
        } else {
            // sem ouvintes: apenas mantém o estado para consultas (barato)
            for (int id = 0; id < Signals.BOUND; id++) held[id] = isDown(Signals.binding(id));
            held[Signals.SPRINTING] = p.isSprinting();
        }
        synced = true;
    }
}
