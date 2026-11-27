package com.musclememory.training;

import com.musclememory.events.Keys;
import com.musclememory.input.InputManager;
import com.musclememory.input.Signal;
import com.musclememory.input.SignalListener;
import com.musclememory.sessions.SessionRecorder;
import com.musclememory.statistics.Indicators;
import com.musclememory.statistics.Session;
import com.musclememory.storage.DataStore;
import com.musclememory.utils.Chat;
import com.musclememory.utils.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;

import java.util.List;
import java.util.Map;

/**
 * Controla o exercício ativo: contagem regressiva, pausa (manual ou automática ao abrir telas),
 * término por repetições/tempo/livre e gravação do resultado. O treinador continua funcionando
 * mesmo com menu e HUD desativados.
 */
public final class TrainingManager implements SignalListener {
    private static final TrainingManager I = new TrainingManager();
    private static final long COUNTDOWN_NS = 3000000000L;

    public static TrainingManager get() { return I; }

    public Exercise ex;
    public TrainingConfig cfg, lastCfg;
    public boolean manualPause;
    public Session lastSession;
    public double elapsedSec;

    private long base, pauseStart;
    private boolean started;

    private TrainingManager() {}

    public boolean isActive() { return ex != null; }
    public boolean isStarted() { return started; }

    /** Converte um instante real (System.nanoTime) para o relógio do exercício. */
    public long exTime(long real) { return real - base; }

    public void start(TrainingConfig c) {
        if (ex != null) finish(true);
        cfg = c;
        lastCfg = c;
        ex = c.info.factory.apply(c);
        manualPause = false;
        started = false;
        pauseStart = 0;
        elapsedSec = 0;
        base = System.nanoTime() + COUNTDOWN_NS;
        InputManager.get().addListener(this);
        Chat.send("Exercício iniciado: \u00a7e" + c.info.name + "\u00a7r (" + c.difficulty.label + "). Pausar: "
                + keyName(Keys.pause) + "  Encerrar: " + keyName(Keys.stop));
    }

    public void repeatLast() {
        if (lastCfg != null) start(lastCfg);
        else Chat.send("Nenhum exercício anterior para repetir.");
    }

    private static String keyName(net.minecraft.client.settings.KeyBinding kb) {
        if (kb == null || kb.getKeyCode() == 0) return "(sem tecla: use /mmt)";
        return Keyboard.getKeyName(kb.getKeyCode());
    }

    public void togglePause() {
        if (ex == null) return;
        manualPause = !manualPause;
        Chat.send(manualPause ? "Exercício pausado." : "Exercício retomado.");
    }

    public void stop() {
        if (ex == null) return;
        finish(true);
    }

    private boolean blocked() {
        Minecraft mc = Minecraft.getMinecraft();
        if (manualPause || mc.thePlayer == null || mc.theWorld == null) return true;
        return mc.currentScreen != null && !ex.allowsGui();
    }

    @Override
    public void onSignal(Signal s) {
        if (ex == null || !started || blocked()) return;
        ex.onSignal(s);
    }

    /** Uma vez por frame, depois do InputManager. */
    public void frame() {
        if (ex == null) return;
        long real = System.nanoTime();
        if (blocked()) {
            if (pauseStart == 0) pauseStart = real;
            return;
        }
        if (pauseStart != 0) {
            base += real - pauseStart;
            pauseStart = 0;
        }
        long t = real - base;
        if (t < 0) return;
        if (!started) {
            started = true;
            ex.start(0);
        }
        elapsedSec = t / 1e9;
        ex.update(t);
        boolean done = ex.finished();
        double dur = cfg.durationSec;
        if (cfg.type == TrainingType.TIME || (ex.timeBased() && cfg.type != TrainingType.FREE)) {
            done |= elapsedSec >= dur;
        } else if (cfg.type == TrainingType.REPS) {
            done |= ex.reps >= cfg.reps;
        }
        if (done) finish(true);
    }

    private void finish(boolean save) {
        Exercise e = ex;
        TrainingConfig c = cfg;
        ex = null;
        started = false;
        InputManager.get().removeListener(this);
        if (e == null) return;
        boolean activity = e.hits + e.misses + e.errors + e.reps > 0;
        if (!save || !activity || elapsedSec < 3) {
            Chat.send("Exercício encerrado sem dados suficientes para registrar.");
            return;
        }
        Session s = SessionRecorder.from(e, c, elapsedSec);
        lastSession = s;
        List<String> records = DataStore.get().addSession(s);
        Chat.send("\u00a7aResultado: " + c.info.name + "\u00a7r  " + e.reps + " reps, " + e.errors + " erros, "
                + com.musclememory.utils.Fmt.dur(elapsedSec));
        String objKey = c.objective.indicator;
        if (s.metrics.containsKey(objKey)) {
            Chat.send("\u2605 Objetivo (" + c.objective.label + "): " + Indicators.label(objKey) + " "
                    + Indicators.format(objKey, s.metrics.get(objKey)));
        }
        for (String key : Indicators.MAIN) {
            if (key.equals(objKey)) continue;
            Double v = s.metrics.get(key);
            if (v != null) Chat.send(Indicators.label(key) + ": " + Indicators.format(key, v));
        }
        for (String r : records) Chat.send("\u00a76" + r);
    }

    // ---------- renderização ----------
    public void renderWorld(float pt) {
        if (ex != null && started && !blocked()) ex.renderWorld(pt);
    }

    public void renderOverlay(Minecraft mc, ScaledResolution sr) {
        if (ex == null) return;
        FontRenderer fr = mc.fontRendererObj;
        int cx = sr.getScaledWidth() / 2, cy = sr.getScaledHeight() / 2;
        if (manualPause) {
            Ui.drawCentered(fr, "PAUSADO", cx, cy - 62, 2f, 0xFFFF55);
        } else if (!started) {
            long rem = base - System.nanoTime();
            Ui.drawCentered(fr, ex.name(), cx, cy - 90, 1.2f, 0xFFFFFF);
            Ui.drawCentered(fr, "Começa em " + Math.max(1, (int) Math.ceil(rem / 1e9)), cx, cy - 62, 2f, 0xFFAA00);
        } else {
            ex.renderOverlay(sr, fr);
        }
        Ui.drawCentered(fr, "Pausar: " + keyName(Keys.pause) + "   Encerrar: " + keyName(Keys.stop),
                cx, sr.getScaledHeight() - 52, 0.8f, 0x999999);
    }

    public double progress() {
        if (ex == null || cfg == null || !started) return 0;
        if (cfg.type == TrainingType.REPS && !ex.timeBased()) return Math.min(1, ex.reps / (double) Math.max(1, cfg.reps));
        if (cfg.type == TrainingType.FREE) return 0;
        return Math.min(1, elapsedSec / Math.max(1, cfg.durationSec));
    }

    public Map<String, Double> liveMetrics() {
        return ex == null ? null : ex.metrics();
    }
}
