package com.musclememory.analysis;

import com.musclememory.input.InputManager;
import com.musclememory.input.Signal;
import com.musclememory.input.SignalListener;
import com.musclememory.input.Signals;
import com.musclememory.statistics.Indicators;
import com.musclememory.statistics.Session;
import com.musclememory.storage.DataStore;
import com.musclememory.utils.AimMath;
import com.musclememory.utils.Chat;
import com.musclememory.utils.DoubleList;
import com.musclememory.utils.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Match Mode: acompanhamento puramente observacional. Só usa o que o cliente enxerga (entradas do
 * próprio jogador, rotação, item na mão, vida própria, inventário). Não toca em pacotes nem em servidores.
 */
public final class MatchAnalyzer implements SignalListener {
    private static final MatchAnalyzer I = new MatchAnalyzer();

    public static MatchAnalyzer get() { return I; }

    public boolean active;
    private long startMs, startNs;
    private boolean autoStarted;

    private int clicks, clicksOnTarget, onTargetMoving, uses, soupUses, jumps, wTaps, sTaps, strafeSwitches,
            slotChanges, invOpens, crafts, soupMoves, damageEvents, sprintToggles;
    private final DoubleList clickIv = new DoubleList(), strafeIv = new DoubleList(), slotIv = new DoubleList(),
            soupSwapToUse = new DoubleList(), hpAtSoup = new DoubleList(), craftCycle = new DoubleList();
    private long lastClickNs, lastSlotNs, lastFUp, bDown, lastStrafeNs, soupSlotNs, lastCraftRef;
    private int lastStrafe;
    private final long[] ring = new long[64];
    private int ringPos, peakCps;
    private double pathDeg, onEntityDelta;
    private long frames, onEntityFrames;
    private float lastHealth = -1;

    private MatchAnalyzer() {}

    public void start() {
        if (active) return;
        reset();
        active = true;
        startMs = System.currentTimeMillis();
        startNs = System.nanoTime();
        InputManager.get().addListener(this);
        Chat.send("Match Mode iniciado (somente observação).");
    }

    private void reset() {
        clicks = clicksOnTarget = onTargetMoving = uses = soupUses = jumps = wTaps = sTaps = strafeSwitches = 0;
        slotChanges = invOpens = crafts = soupMoves = damageEvents = sprintToggles = 0;
        clickIv.clear(); strafeIv.clear(); slotIv.clear(); soupSwapToUse.clear(); hpAtSoup.clear(); craftCycle.clear();
        lastClickNs = lastSlotNs = lastFUp = bDown = lastStrafeNs = soupSlotNs = lastCraftRef = 0;
        lastStrafe = 0;
        peakCps = 0;
        ringPos = 0;
        java.util.Arrays.fill(ring, 0L);
        pathDeg = onEntityDelta = 0;
        frames = onEntityFrames = 0;
        lastHealth = -1;
    }

    public double seconds() { return active ? (System.nanoTime() - startNs) / 1e9 : 0; }

    public void toggle() {
        if (active) stop(true); else start();
    }

    public void stop(boolean save) {
        if (!active) return;
        active = false;
        InputManager.get().removeListener(this);
        double dur = (System.nanoTime() - startNs) / 1e9;
        if (!save || dur < 15 || clicks == 0) {
            Chat.send("Match Mode encerrado (dados insuficientes para registrar: mínimo 15 s e 1 clique).");
            return;
        }
        Session s = new Session();
        s.id = UUID.randomUUID().toString();
        s.timestamp = System.currentTimeMillis();
        s.module = "MATCH";
        s.exercise = "Match Mode";
        s.difficulty = -1;
        s.objective = "-";
        s.reps = clicks;
        s.errors = damageEvents;
        s.durationSec = dur;
        s.metrics.putAll(metrics());
        List<String> rec = DataStore.get().addSession(s);
        Chat.send("\u00a7aResumo do Match (" + Fmt.dur(dur) + "):");
        for (String l : lines()) Chat.send(l);
        for (String r : rec) Chat.send("\u00a76" + r);
    }

    public java.util.Map<String, Double> metrics() {
        java.util.Map<String, Double> m = new java.util.LinkedHashMap<String, Double>();
        double dur = Math.max(1, seconds());
        if (clicks >= 5) m.put(Indicators.ACCURACY, 100.0 * clicksOnTarget / clicks);
        put(m, Indicators.CONSISTENCY, clickIv.size() >= 5 ? clickIv.consistency() : Double.NaN);
        if (onEntityFrames >= 30) {
            m.put(Indicators.AIM_STABILITY, 100.0 * (1.0 - AimMath.clamp(onEntityDelta / onEntityFrames / 2.0, 0, 1)));
        }
        if (soupSwapToUse.size() >= 2) m.put(Indicators.REACTION, soupSwapToUse.mean());
        if (clicksOnTarget >= 3) m.put(Indicators.COMBAT, 100.0 * onTargetMoving / clicksOnTarget);
        if (craftCycle.size() >= 1) {
            double avg = craftCycle.mean();
            m.put(Indicators.AVG_CYCLE, avg);
            m.put(Indicators.RECRAFT, Math.max(0, Math.min(1, (8000.0 - avg) / 6000.0)) * 100.0);
        }
        if (clicks > 0) m.put(Indicators.AVG_CPS, clicks / dur);
        if (peakCps > 0) m.put(Indicators.PEAK_CPS, (double) peakCps);
        if (pathDeg > 0) m.put(Indicators.PATH, pathDeg);
        put(m, Indicators.AVG_INTERVAL, clickIv.mean());
        return m;
    }

    private static void put(java.util.Map<String, Double> m, String k, double v) { if (Fmt.ok(v)) m.put(k, v); }

    /** Linhas de estatísticas para o menu, o HUD e o resumo. Métricas não observáveis ficam "indisponível". */
    public List<String> lines() {
        List<String> l = new ArrayList<String>();
        java.util.Map<String, Double> m = metrics();
        l.add("Cliques: " + clicks + "  (CPS médio " + fmt(m.get(Indicators.AVG_CPS)) + ", pico " + peakCps + ")");
        l.add("Cliques com alvo na mira: " + clicksOnTarget + "  -> Accuracy " + pctOf(m.get(Indicators.ACCURACY)));
        l.add("Consistência de cliques: " + pctOf(m.get(Indicators.CONSISTENCY)));
        l.add("Combat Execution (golpes no alvo em movimento): " + pctOf(m.get(Indicators.COMBAT)));
        l.add("Aim Stability (mira no alvo): " + pctOf(m.get(Indicators.AIM_STABILITY)));
        l.add("W-taps: " + wTaps + "  S-taps: " + sTaps + "  trocas de strafe: " + strafeSwitches
                + (strafeIv.size() > 0 ? " (média " + Fmt.ms(strafeIv.mean()) + ")" : ""));
        l.add("Trocas de slot: " + slotChanges + (slotIv.size() > 0 ? " (média " + Fmt.ms(slotIv.mean()) + ")" : "")
                + "  Pulos: " + jumps + "  Sprints: " + sprintToggles);
        l.add("Sopas usadas: " + soupUses + "  Troca->uso: " + Fmt.ms(m.containsKey(Indicators.REACTION) ? m.get(Indicators.REACTION) : Double.NaN)
                + "  Vida média ao usar: " + (hpAtSoup.size() > 0 ? Fmt.f(hpAtSoup.mean() / 2.0, 1) + " \u2764" : Fmt.NA));
        l.add("Inventário abertos: " + invOpens + "  Recrafts: " + crafts + "  Sopas à hotbar: " + soupMoves);
        l.add("Danos recebidos (vida própria): " + damageEvents + "  Mira percorrida: " + Fmt.f(pathDeg, 0) + "°");
        return l;
    }

    private static String fmt(Double d) { return d == null ? Fmt.NA : Fmt.f(d, 1); }
    private static String pctOf(Double d) { return d == null ? Fmt.NA : Fmt.pct(d); }

    // ---------- coleta ----------
    @Override
    public void onSignal(Signal s) {
        if (!active) return;
        Minecraft mc = Minecraft.getMinecraft();
        long ns = s.ns;
        InputManager im = InputManager.get();
        switch (s.id) {
            case Signals.ATTACK:
                if (!s.down) break;
                clicks++;
                if (lastClickNs > 0 && ns - lastClickNs < 1000000000L) clickIv.add((ns - lastClickNs) / 1e6);
                lastClickNs = ns;
                ring[ringPos] = ns;
                ringPos = (ringPos + 1) & 63;
                int c = 0;
                for (long r : ring) if (r != 0 && ns - r <= 1000000000L) c++;
                if (c > peakCps) peakCps = c;
                MovingObjectPosition mop = mc.objectMouseOver;
                if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
                    clicksOnTarget++;
                    if (im.isHeld(Signals.LEFT) || im.isHeld(Signals.RIGHT) || im.isHeld(Signals.FORWARD)
                            || im.isHeld(Signals.BACK)) onTargetMoving++;
                }
                break;
            case Signals.USE:
                if (!s.down) break;
                uses++;
                if (mc.thePlayer != null) {
                    ItemStack h = mc.thePlayer.getHeldItem();
                    if (h != null && h.getItem() == Items.mushroom_stew) {
                        soupUses++;
                        hpAtSoup.add(mc.thePlayer.getHealth());
                        if (soupSlotNs > 0 && ns - soupSlotNs < 3000000000L) soupSwapToUse.add((ns - soupSlotNs) / 1e6);
                        soupSlotNs = 0;
                    }
                }
                break;
            case Signals.SLOT:
                slotChanges++;
                if (lastSlotNs > 0 && ns - lastSlotNs < 3000000000L) slotIv.add((ns - lastSlotNs) / 1e6);
                lastSlotNs = ns;
                soupSlotNs = 0;
                if (mc.thePlayer != null && s.slot >= 0 && s.slot < 9) {
                    ItemStack st = mc.thePlayer.inventory.mainInventory[s.slot];
                    if (st != null && st.getItem() == Items.mushroom_stew) soupSlotNs = ns;
                }
                break;
            case Signals.JUMP:
                if (s.down) jumps++;
                break;
            case Signals.SPRINTING:
                if (s.down) sprintToggles++;
                break;
            case Signals.FORWARD:
                if (!s.down) lastFUp = ns;
                else if (lastFUp > 0 && ns - lastFUp < 350000000L) { wTaps++; lastFUp = 0; }
                break;
            case Signals.BACK:
                if (s.down) bDown = ns;
                else if (bDown > 0 && ns - bDown < 350000000L) { sTaps++; bDown = 0; }
                break;
            case Signals.LEFT:
            case Signals.RIGHT:
                if (!s.down) break;
                int dir = s.id == Signals.LEFT ? -1 : 1;
                if (lastStrafe != 0 && lastStrafe != dir) {
                    strafeSwitches++;
                    if (ns - lastStrafeNs < 2000000000L) strafeIv.add((ns - lastStrafeNs) / 1e6);
                }
                lastStrafe = dir;
                lastStrafeNs = ns;
                break;
            case Signals.INV_STATE:
                if (s.down) { invOpens++; lastCraftRef = ns; }
                break;
            case Signals.CRAFT_DONE:
                crafts++;
                if (lastCraftRef > 0) craftCycle.add((ns - lastCraftRef) / 1e6);
                lastCraftRef = ns;
                break;
            case Signals.HOTBAR_SOUP:
                soupMoves++;
                break;
            default:
                break;
        }
    }

    /** Chamado a cada frame. */
    public void frame() {
        Minecraft mc = Minecraft.getMinecraft();
        boolean inWorld = mc.thePlayer != null && mc.theWorld != null;
        if (!inWorld) {
            if (active) stop(true);
            autoStarted = false;
            return;
        }
        if (!active) {
            if (DataStore.get().settings.matchAutoStart && !autoStarted) {
                autoStarted = true;
                start();
            }
            return;
        }
        InputManager im = InputManager.get();
        if (mc.currentScreen == null) {
            double step = Math.hypot(im.dYaw, im.dPitch);
            pathDeg += step;
            frames++;
            MovingObjectPosition mop = mc.objectMouseOver;
            if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
                onEntityFrames++;
                onEntityDelta += step;
            }
        }
        float hp = mc.thePlayer.getHealth();
        if (lastHealth >= 0 && hp < lastHealth - 0.01f) damageEvents++;
        lastHealth = hp;
    }
}
