package com.musclememory.gui;

import com.musclememory.analysis.MatchAnalyzer;
import com.musclememory.config.Settings;
import com.musclememory.config.Settings.ModuleConfig;
import com.musclememory.events.Keys;
import com.musclememory.statistics.Indicators;
import com.musclememory.statistics.RecordEntry;
import com.musclememory.statistics.Session;
import com.musclememory.statistics.Statistics;
import com.musclememory.statistics.StatsQuery;
import com.musclememory.storage.DataStore;
import com.musclememory.training.Difficulty;
import com.musclememory.training.ExerciseInfo;
import com.musclememory.training.ExerciseRegistry;
import com.musclememory.training.Objective;
import com.musclememory.training.TrainingConfig;
import com.musclememory.training.TrainingManager;
import com.musclememory.training.TrainingModule;
import com.musclememory.training.TrainingType;
import com.musclememory.utils.Chat;
import com.musclememory.utils.Fmt;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Menu principal: Dashboard, cinco módulos, Match Analysis, Statistics e Settings. */
public class MenuScreen extends GuiScreen {
    private enum Page {
        DASH("Dashboard"), MOVEMENT("Movement Memory"), AIM("Aim Memory"), SOUP("Soup Memory"),
        COMBAT("Combat Memory"), REFLEX("Reflex Training"), MATCH("Match Analysis"), STATS("Statistics"),
        SETTINGS("Settings");
        final String label;
        Page(String l) { label = l; }
    }

    private static final String[] CHART_KEYS;
    static {
        List<String> k = new ArrayList<String>();
        for (String s : Indicators.MAIN) k.add(s);
        k.add(Indicators.BEST_STREAK); k.add(Indicators.AVG_INTERVAL); k.add(Indicators.PATH);
        k.add(Indicators.LOCATE); k.add(Indicators.AVG_CYCLE); k.add(Indicators.AVG_CPS);
        CHART_KEYS = k.toArray(new String[0]);
    }
    private static final String[] PERIODS = {"Hoje", "Últimos 7 dias", "Geral"};

    private static Page page = Page.DASH;
    private static int stMod = 0, stInd = 0, stPeriod = 1, stEx = 0;
    private static String status = "";

    private int x0, cw;
    private final List<String> lines = new ArrayList<String>();
    private double[] series = new double[0];

    private Settings st() { return DataStore.get().settings; }

    private TrainingModule moduleOf(Page p) {
        switch (p) {
            case MOVEMENT: return TrainingModule.MOVEMENT;
            case AIM: return TrainingModule.AIM;
            case SOUP: return TrainingModule.SOUP;
            case COMBAT: return TrainingModule.COMBAT;
            case REFLEX: return TrainingModule.REFLEX;
            default: return null;
        }
    }

    private GuiButton btn(int id, int x, int y, int w, String t) {
        GuiButton b = new GuiButton(id, x, y, w, 20, t);
        buttonList.add(b);
        return b;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        lines.clear();
        x0 = 136;
        cw = width - x0 - 10;
        for (Page p : Page.values()) {
            GuiButton b = btn(100 + p.ordinal(), 8, 24 + p.ordinal() * 22, 118, p.label);
            b.enabled = p != page;
        }
        TrainingModule tm = moduleOf(page);
        if (tm != null) initModule(tm);
        else if (page == Page.DASH) initDash();
        else if (page == Page.MATCH) initMatch();
        else if (page == Page.STATS) initStats();
        else initSettings();
    }

    // ---------------- Dashboard ----------------
    private void initDash() {
        btn(300, x0, height - 30, cw / 2 - 2, "Repetir último exercício");
        btn(301, x0 + cw / 2 + 2, height - 30, cw / 2 - 2, MatchAnalyzer.get().active ? "Parar Match Mode" : "Iniciar Match Mode");
        DataStore ds = DataStore.get();
        Statistics s = ds.stats;
        long now = System.currentTimeMillis();
        int sess7 = 0;
        double sec7 = 0;
        for (int i = 0; i < 7; i++) {
            Statistics.DayTotals d = s.days.get(Fmt.day(now - i * 86400000L));
            if (d != null) { sess7 += d.sessions; sec7 += d.seconds; }
        }
        Statistics.DayTotals today = s.days.get(ds.today());
        int total = 0;
        double totalSec = 0;
        for (Statistics.ModuleTotals m : s.modules.values()) { total += m.sessions; totalSec += m.seconds; }
        lines.add("\u00a7eHoje: \u00a7f" + (today == null ? 0 : today.sessions) + " sessões, "
                + Fmt.dur(today == null ? 0 : today.seconds) + " treinados");
        lines.add("\u00a7eÚltimos 7 dias: \u00a7f" + sess7 + " sessões, " + Fmt.dur(sec7));
        lines.add("\u00a7eGeral: \u00a7f" + total + " sessões, " + Fmt.dur(totalSec));
        lines.add("");
        for (TrainingModule m : TrainingModule.values()) {
            Statistics.ModuleTotals t = s.modules.get(m.name());
            if (t == null) { lines.add("\u00a77" + m.label + ": sem sessões"); continue; }
            double acc = s.average(m.name(), Indicators.ACCURACY);
            lines.add("\u00a7a" + m.label + "\u00a7f: " + t.sessions + " sessões, precisão média " + Fmt.pct(acc));
        }
        lines.add("");
        Session last = ds.sessions.isEmpty() ? null : ds.sessions.get(ds.sessions.size() - 1);
        if (last != null) {
            lines.add("\u00a7eÚltima sessão: \u00a7f" + last.exercise + " (" + Fmt.dateTime(last.timestamp) + ", "
                    + Fmt.dur(last.durationSec) + ")");
            for (String k : Indicators.MAIN) {
                Double v = last.metrics.get(k);
                if (v != null) lines.add("   " + Indicators.label(k) + ": " + Indicators.format(k, v));
            }
        } else {
            lines.add("\u00a77Nenhuma sessão registrada ainda. Escolha um módulo ao lado e inicie um exercício.");
        }
    }

    // ---------------- Módulos ----------------
    private int startY(TrainingModule tm) { return tm == TrainingModule.SOUP ? 198 : 176; }

    private void initModule(TrainingModule tm) {
        List<ExerciseInfo> list = ExerciseRegistry.list(tm);
        ModuleConfig c = st().cfg(tm.name());
        if (c.exercise >= list.size()) c.exercise = 0;
        btn(200, x0, 28, 20, "<");
        btn(201, x0 + cw - 20, 28, 20, ">");
        btn(202, x0, 52, cw, "Dificuldade: " + Difficulty.of(c.difficulty).label);
        btn(203, x0, 76, 20, "-");
        btn(204, x0 + cw - 20, 76, 20, "+");
        btn(205, x0, 100, 20, "-");
        btn(206, x0 + cw - 20, 100, 20, "+");
        btn(207, x0, 124, cw, "Objetivo: " + Objective.of(c.objective).label);
        btn(208, x0, 148, cw, "Tipo de treino: " + TrainingType.of(c.type).label);
        if (tm == TrainingModule.SOUP) {
            btn(209, x0, 174, cw / 2 - 2, "Slot da espada: " + (st().swordSlot + 1));
            btn(210, x0 + cw / 2 + 2, 174, cw / 2 - 2, "Slot da sopa: " + (st().soupSlot + 1));
        }
        btn(211, x0, startY(tm), cw / 2 - 2, TrainingManager.get().isActive() ? "Reiniciar exercício" : "Iniciar exercício");
        GuiButton stop = btn(212, x0 + cw / 2 + 2, startY(tm), cw / 2 - 2, "Encerrar exercício atual");
        stop.enabled = TrainingManager.get().isActive();
        // últimos resultados do exercício selecionado
        if (!list.isEmpty()) {
            ExerciseInfo info = list.get(c.exercise);
            lines.add("\u00a7eÚltimos resultados (" + info.name + "):");
            int shown = 0;
            List<Session> ss = DataStore.get().sessions;
            for (int i = ss.size() - 1; i >= 0 && shown < 3; i--) {
                Session s = ss.get(i);
                if (!s.exercise.equals(info.name)) continue;
                lines.add("\u00a7f" + Fmt.dateTime(s.timestamp) + " [" + Difficulty.of(s.difficulty).label + "] precisão "
                        + Fmt.pct(s.metric(Indicators.ACCURACY)) + ", reação " + Fmt.ms(s.metric(Indicators.REACTION))
                        + ", consist. " + Fmt.pct(s.metric(Indicators.CONSISTENCY)));
                shown++;
            }
            if (shown == 0) lines.add("\u00a77Nenhuma sessão deste exercício ainda.");
        }
    }

    private void actModule(int id, TrainingModule tm) {
        List<ExerciseInfo> list = ExerciseRegistry.list(tm);
        ModuleConfig c = st().cfg(tm.name());
        switch (id) {
            case 200: c.exercise = (c.exercise - 1 + list.size()) % list.size(); break;
            case 201: c.exercise = (c.exercise + 1) % list.size(); break;
            case 202: c.difficulty = (c.difficulty + 1) % 5; break;
            case 203: c.reps = Math.max(5, c.reps - 5); break;
            case 204: c.reps = Math.min(500, c.reps + 5); break;
            case 205: c.duration = Math.max(15, c.duration - 15); break;
            case 206: c.duration = Math.min(1800, c.duration + 15); break;
            case 207: c.objective = (c.objective + 1) % 3; break;
            case 208: c.type = (c.type + 1) % 3; break;
            case 209: st().swordSlot = (st().swordSlot + 1) % 9; break;
            case 210: st().soupSlot = (st().soupSlot + 1) % 9; break;
            case 211: {
                if (list.isEmpty()) break;
                DataStore.get().saveSettings();
                TrainingConfig cfg = new TrainingConfig(list.get(c.exercise), Difficulty.of(c.difficulty), c.reps,
                        c.duration, Objective.of(c.objective), TrainingType.of(c.type));
                TrainingManager.get().start(cfg);
                mc.displayGuiScreen(null);
                return;
            }
            case 212: TrainingManager.get().stop(); break;
            default: break;
        }
        DataStore.get().saveSettings();
        initGui();
    }

    // ---------------- Match ----------------
    private void initMatch() {
        btn(400, x0, 28, cw, MatchAnalyzer.get().active ? "Parar e salvar Match Mode" : "Iniciar Match Mode");
        btn(401, x0, 52, cw, "Iniciar automaticamente ao entrar no mundo: " + (st().matchAutoStart ? "SIM" : "NÃO"));
    }

    // ---------------- Estatísticas ----------------
    private String statModule() {
        return stMod == 0 ? "ALL" : TrainingModule.values()[stMod - 1].name();
    }

    private List<ExerciseInfo> statExercises() {
        if (stMod == 0) return new ArrayList<ExerciseInfo>();
        return ExerciseRegistry.list(TrainingModule.values()[stMod - 1]);
    }

    private void initStats() {
        List<ExerciseInfo> exl = statExercises();
        if (stEx > exl.size()) stEx = 0;
        String mod = stMod == 0 ? "Todos" : TrainingModule.values()[stMod - 1].label;
        btn(500, x0, 26, cw / 2 - 2, "Módulo: " + mod);
        btn(502, x0 + cw / 2 + 2, 26, cw / 2 - 2, "Período: " + PERIODS[stPeriod]);
        btn(501, x0, 48, cw / 2 - 2, Indicators.label(CHART_KEYS[stInd]));
        GuiButton e = btn(503, x0 + cw / 2 + 2, 48, cw / 2 - 2, "Exercício: " + (stEx == 0 ? "Todos" : exl.get(stEx - 1).name));
        e.enabled = !exl.isEmpty();
        int bw = cw / 4 - 2;
        btn(504, x0, height - 28, bw, "Exportar");
        btn(505, x0 + cw / 4, height - 28, bw, "Importar");
        btn(506, x0 + cw / 2, height - 28, bw, "Backup");
        btn(507, x0 + 3 * cw / 4, height - 28, bw, "Restaurar");

        String exName = stEx == 0 || exl.isEmpty() ? null : exl.get(stEx - 1).name;
        List<Session> filtered = StatsQuery.filter(DataStore.get().sessions, statModule(), exName, stPeriod);
        series = StatsQuery.series(filtered, CHART_KEYS[stInd]);

        Session[] two = StatsQuery.lastTwo(DataStore.get().sessions, statModule(), exName);
        lines.add("\u00a7eComparação entre as duas últimas sessões do mesmo exercício:");
        if (two == null) {
            lines.add("\u00a77Indisponível: são necessárias 2 sessões do mesmo exercício e dificuldade.");
        } else {
            lines.add("\u00a7f" + two[1].exercise + " (" + Fmt.dateTime(two[0].timestamp) + " -> " + Fmt.dateTime(two[1].timestamp) + ")");
            for (String k : Indicators.MAIN) {
                Double a = two[0].metrics.get(k), b = two[1].metrics.get(k);
                if (a == null || b == null) continue;
                double diff = b - a;
                boolean good = Indicators.lowerIsBetter(k) ? diff < 0 : diff > 0;
                lines.add("  " + Indicators.label(k) + ": " + Indicators.format(k, a) + " -> " + Indicators.format(k, b)
                        + (Math.abs(diff) < 1e-9 ? "" : (good ? " \u00a7a(melhorou)" : " \u00a7c(piorou)")));
            }
        }
        lines.add("\u00a7ePersonal bests:");
        List<RecordEntry> recs = new ArrayList<RecordEntry>();
        for (Map.Entry<String, RecordEntry> en : DataStore.get().records.entrySet()) {
            RecordEntry r = en.getValue();
            if (exName != null && !exName.equals(r.exercise)) continue;
            if (stMod != 0) {
                boolean inMod = false;
                for (ExerciseInfo i : exl) if (i.name.equals(r.exercise)) inMod = true;
                if (!inMod && stMod != TrainingModule.MATCH.ordinal() + 1) continue;
                if (stMod == TrainingModule.MATCH.ordinal() + 1 && !"Match Mode".equals(r.exercise)) continue;
            }
            recs.add(r);
        }
        Collections.sort(recs, new Comparator<RecordEntry>() {
            public int compare(RecordEntry a, RecordEntry b) { return Long.compare(b.timestamp, a.timestamp); }
        });
        for (int i = 0; i < Math.min(5, recs.size()); i++) {
            RecordEntry r = recs.get(i);
            lines.add("  " + r.exercise + " [" + (r.difficulty < 0 ? "-" : Difficulty.of(r.difficulty).label) + "] "
                    + Indicators.label(r.metric) + ": " + Indicators.format(r.metric, r.value));
        }
        if (recs.isEmpty()) lines.add("\u00a77  Nenhum recorde ainda.");
    }

    private void actStats(int id) {
        switch (id) {
            case 500: stMod = (stMod + 1) % (TrainingModule.values().length + 1); stEx = 0; break;
            case 501: stInd = (stInd + 1) % CHART_KEYS.length; break;
            case 502: stPeriod = (stPeriod + 1) % 3; break;
            case 503: stEx = (stEx + 1) % (statExercises().size() + 1); break;
            case 504: status = DataStore.get().export(); break;
            case 505: status = DataStore.get().importData(); break;
            case 506: status = DataStore.get().backupNow(); break;
            case 507: status = DataStore.get().restoreLatest(); break;
            default: break;
        }
        initGui();
    }

    // ---------------- Configurações ----------------
    private static String onOff(boolean b) { return b ? "LIGADO" : "DESLIGADO"; }

    private void initSettings() {
        Settings s = st();
        int hw = cw / 2 - 2, x1 = x0 + cw / 2 + 2;
        btn(600, x0, 26, hw, "Menu: " + onOff(s.menuEnabled));
        btn(601, x1, 26, hw, "HUD: " + onOff(s.hudEnabled));
        btn(602, x0, 50, cw, "Editar HUD (mover, tamanho, transparência)");
        btn(603, x0, 78, hw, "Exercício/Objetivo: " + onOff(s.showExercise));
        btn(604, x1, 78, hw, "Tempo: " + onOff(s.showTime));
        btn(605, x0, 100, hw, "Repetições: " + onOff(s.showReps));
        btn(606, x1, 100, hw, "Precisão: " + onOff(s.showAccuracy));
        btn(607, x0, 122, hw, "Reação: " + onOff(s.showReaction));
        btn(608, x1, 122, hw, "Sequência: " + onOff(s.showStreak));
        btn(609, x0, 144, hw, "Barra de progresso: " + onOff(s.showProgress));
        btn(610, x1, 144, hw, "Match auto: " + onOff(s.matchAutoStart));
        btn(611, x0, 172, hw, "Slot da espada: " + (s.swordSlot + 1));
        btn(612, x1, 172, hw, "Slot da sopa: " + (s.soupSlot + 1));
    }

    private void actSettings(int id) {
        Settings s = st();
        switch (id) {
            case 600:
                s.menuEnabled = false;
                DataStore.get().saveSettings();
                mc.displayGuiScreen(null);
                Chat.send("Menu desativado. Reative com a tecla \"Ativar/desativar menu\" ou /mmt menu on. O treinador continua funcionando.");
                return;
            case 601: s.hudEnabled = !s.hudEnabled; break;
            case 602: mc.displayGuiScreen(new HudEditorScreen(this)); return;
            case 603: s.showExercise = !s.showExercise; break;
            case 604: s.showTime = !s.showTime; break;
            case 605: s.showReps = !s.showReps; break;
            case 606: s.showAccuracy = !s.showAccuracy; break;
            case 607: s.showReaction = !s.showReaction; break;
            case 608: s.showStreak = !s.showStreak; break;
            case 609: s.showProgress = !s.showProgress; break;
            case 610: s.matchAutoStart = !s.matchAutoStart; break;
            case 611: s.swordSlot = (s.swordSlot + 1) % 9; break;
            case 612: s.soupSlot = (s.soupSlot + 1) % 9; break;
            default: break;
        }
        DataStore.get().saveSettings();
        initGui();
    }

    // ---------------- eventos ----------------
    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        int id = b.id;
        if (id >= 100 && id < 100 + Page.values().length) {
            page = Page.values()[id - 100];
            initGui();
            return;
        }
        TrainingModule tm = moduleOf(page);
        if (tm != null && id >= 200 && id < 300) { actModule(id, tm); return; }
        if (id == 300) {
            if (TrainingManager.get().lastCfg == null) { status = "Nenhum exercício anterior."; initGui(); return; }
            TrainingManager.get().repeatLast();
            mc.displayGuiScreen(null);
            return;
        }
        if (id == 301 || id == 400) { MatchAnalyzer.get().toggle(); initGui(); return; }
        if (id == 401) { st().matchAutoStart = !st().matchAutoStart; DataStore.get().saveSettings(); initGui(); return; }
        if (id >= 500 && id < 600) { actStats(id); return; }
        if (id >= 600 && id < 700) actSettings(id);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (Keys.menu != null && key == Keys.menu.getKeyCode() && key != 0) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawRect(x0 - 6, 8, width - 4, height - 4, 0x88000000);
        drawString(fontRendererObj, "\u00a76Muscle Memory Trainer", 8, 8, 0xFFFFFF);
        drawString(fontRendererObj, "\u00a7l" + page.label, x0, 12, 0xFFFFFF);
        TrainingModule tm = moduleOf(page);
        int ty = 36;
        if (tm != null) drawModule(tm);
        else if (page == Page.DASH) ty = 30;
        else if (page == Page.MATCH) {
            ty = 80;
            drawString(fontRendererObj, MatchAnalyzer.get().active
                    ? "\u00a7aMatch ativo: " + Fmt.dur(MatchAnalyzer.get().seconds()) + "  (somente observação)"
                    : "\u00a77Match inativo. Estatísticas da partida atual aparecem aqui.", x0, 78, 0xFFFFFF);
            ty = 94;
            if (MatchAnalyzer.get().active) {
                int y = ty;
                for (String l : MatchAnalyzer.get().lines()) { drawString(fontRendererObj, l, x0, y, 0xFFFFFF); y += 12; }
            } else {
                drawString(fontRendererObj, "Métricas que o cliente não consegue observar são exibidas como \"indisponível\".", x0, ty, 0xAAAAAA);
            }
            ty = -1;
        } else if (page == Page.STATS) {
            ChartRenderer.draw(mc, x0, 72, cw, 92, series, CHART_KEYS[stInd]);
            ty = 172;
        } else if (page == Page.SETTINGS) {
            ty = 200;
            drawString(fontRendererObj, "Menu e HUD são independentes. Desativar a interface não interrompe o treinador.", x0, ty, 0xAAAAAA);
            drawString(fontRendererObj, "Teclas configuráveis: Controles > Muscle Memory Trainer.", x0, ty + 12, 0xAAAAAA);
            drawString(fontRendererObj, "Comandos: /mmt menu|hud|pause|stop|repeat|match", x0, ty + 24, 0xAAAAAA);
            ty = -1;
        }
        if (ty >= 0 && tm == null) {
            int y = ty;
            for (String l : lines) {
                if (y > height - 40) break;
                drawString(fontRendererObj, l, x0, y, 0xFFFFFF);
                y += 11;
            }
        }
        if (!status.isEmpty()) drawString(fontRendererObj, "\u00a7b" + status, x0, height - 42, 0xFFFFFF);
        super.drawScreen(mx, my, pt);
    }

    private void drawModule(TrainingModule tm) {
        List<ExerciseInfo> list = ExerciseRegistry.list(tm);
        ModuleConfig c = st().cfg(tm.name());
        if (list.isEmpty()) return;
        ExerciseInfo info = list.get(Math.min(c.exercise, list.size() - 1));
        drawCenteredString(fontRendererObj, "\u00a7e" + info.name + (info.timeBased ? " \u00a77(por tempo)" : ""), x0 + cw / 2, 34, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Repetições: " + c.reps, x0 + cw / 2, 82, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Duração: " + c.duration + " s", x0 + cw / 2, 106, 0xFFFFFF);
        int y = startY(tm) + 26;
        drawString(fontRendererObj, "\u00a77" + info.description, x0, y, 0xFFFFFF);
        y += 16;
        for (String l : lines) {
            if (y > height - 14) break;
            drawString(fontRendererObj, l, x0, y, 0xFFFFFF);
            y += 11;
        }
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
