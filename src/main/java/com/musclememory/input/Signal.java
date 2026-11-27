package com.musclememory.input;

/** Evento de entrada física observado (nunca simulado). ns = System.nanoTime() real. */
public final class Signal {
    public final long ns;
    public final int id;
    public final boolean down;
    public final int slot;

    public Signal(long ns, int id, boolean down, int slot) {
        this.ns = ns;
        this.id = id;
        this.down = down;
        this.slot = slot;
    }
}
