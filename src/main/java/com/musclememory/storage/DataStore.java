package com.musclememory.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.musclememory.config.Settings;
import com.musclememory.statistics.Indicators;
import com.musclememory.statistics.RecordEntry;
import com.musclememory.statistics.Session;
import com.musclememory.statistics.Statistics;
import com.musclememory.utils.Fmt;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * Todo o estado persistido em .minecraft/config/musclememorytrainer/. Escritas são atômicas e feitas em
 * uma thread própria (salvamento controlado). Nenhuma conexão externa.
 */
public final class DataStore {
    private static final DataStore I = new DataStore();
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int MAX_SESSIONS = 20000;
    private static final int MAX_BACKUPS = 10;

    public static DataStore get() { return I; }

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private File dir, histDir, backupDir, exportDir;
    public Settings settings = new Settings();
    public Statistics stats = new Statistics();
    public List<Session> sessions = new ArrayList<Session>();
    public Map<String, RecordEntry> records = new LinkedHashMap<String, RecordEntry>();
    public String status = "";

    private final ExecutorService io = Executors.newSingleThreadExecutor(new ThreadFactory() {
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "MMT-IO");
            t.setDaemon(true);
            return t;
        }
    });

    private static class Bundle {
        int version = 1;
        Settings settings;
        Statistics statistics;
        List<Session> sessions;
        Map<String, RecordEntry> records;
    }

    private DataStore() {}

    // ---------- carregamento ----------
    public synchronized void load(File mcDir) {
        dir = new File(mcDir, "config/musclememorytrainer");
        histDir = new File(dir, "history");
        backupDir = new File(dir, "backups");
        exportDir = new File(dir, "export");
        histDir.mkdirs();
        backupDir.mkdirs();
        exportDir.mkdirs();
        loadFiles();
        backupNow();
    }

    private File fSettings() { return new File(dir, "settings.json"); }
    private File fStats() { return new File(dir, "statistics.json"); }
    private File fSessions() { return new File(histDir, "sessions.json"); }
    private File fRecords() { return new File(histDir, "records.json"); }

    private void loadFiles() {
        Settings s = read(fSettings(), Settings.class);
        settings = s != null ? s : new Settings();
        Statistics st = read(fStats(), Statistics.class);
        Type lt = new TypeToken<List<Session>>() {}.getType();
        List<Session> ss = read(fSessions(), lt);
        sessions = ss != null ? ss : new ArrayList<Session>();
        Type mt = new TypeToken<LinkedHashMap<String, RecordEntry>>() {}.getType();
        Map<String, RecordEntry> rc = read(fRecords(), mt);
        records = rc != null ? rc : new LinkedHashMap<String, RecordEntry>();
        if (st != null) {
            stats = st;
        } else {
            rebuildStats();
        }
    }

    /** Lê um JSON; se estiver corrompido, move para .corrupt e tenta recuperar do último backup. */
    private <T> T read(File f, Type type) {
        T v = parse(f, type);
        if (v != null || !f.exists()) return v;
        File corrupt = new File(f.getPath() + ".corrupt-" + System.currentTimeMillis());
        f.renameTo(corrupt);
        File b = latestBackup();
        if (b != null) {
            File bf = new File(b, f.getName());
            if (bf.exists()) {
                v = parse(bf, type);
                if (v != null) {
                    try { Files.copy(bf.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}
                    status = "Arquivo " + f.getName() + " corrompido: recuperado do backup.";
                }
            }
        }
        return v;
    }

    private <T> T parse(File f, Type type) {
        if (!f.exists()) return null;
        try {
            String json = new String(Files.readAllBytes(f.toPath()), UTF8);
            return gson.fromJson(json, type);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- gravação ----------
    private void write(final File f, final String json) {
        io.execute(new Runnable() {
            public void run() {
                try {
                    File tmp = new File(f.getPath() + ".tmp");
                    Files.write(tmp.toPath(), json.getBytes(UTF8));
                    try {
                        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                    } catch (Exception e) {
                        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException ignored) {}
            }
        });
    }

    public synchronized void saveSettings() { if (dir != null) write(fSettings(), gson.toJson(settings)); }
    public synchronized void saveStats() { if (dir != null) write(fStats(), gson.toJson(stats)); }
    public synchronized void saveSessions() {
        if (dir != null) write(fSessions(), gson.toJson(new ArrayList<Session>(sessions)));
    }
    public synchronized void saveRecords() { if (dir != null) write(fRecords(), gson.toJson(records)); }

    public synchronized void saveAll() {
        saveSettings();
        saveStats();
        saveSessions();
        saveRecords();
    }

    public void flushAndShutdown() {
        saveAll();
        io.shutdown();
        try { io.awaitTermination(5, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
    }

    // ---------- sessões e recordes ----------
    /** Adiciona a sessão, atualiza agregados e recordes. Retorna mensagens de novos recordes. */
    public synchronized List<String> addSession(Session s) {
        sessions.add(s);
        while (sessions.size() > MAX_SESSIONS) sessions.remove(0);
        stats.add(s);
        List<String> msgs = new ArrayList<String>();
        for (String key : Indicators.RECORD_KEYS) {
            Double v = s.metrics.get(key);
            if (v == null) continue;
            String rk = s.exercise + "|" + s.difficulty + "|" + key;
            RecordEntry old = records.get(rk);
            boolean better = old == null
                    || (Indicators.lowerIsBetter(key) ? v < old.value : v > old.value);
            if (better) {
                records.put(rk, new RecordEntry(v, s.timestamp, s.exercise, s.difficulty, key));
                if (old != null) {
                    msgs.add("Novo recorde em " + s.exercise + ": " + Indicators.label(key) + " "
                            + Indicators.format(key, v) + " (antes " + Indicators.format(key, old.value) + ")");
                }
            }
        }
        saveSessions();
        saveStats();
        saveRecords();
        return msgs;
    }

    public synchronized void rebuildStats() {
        stats = new Statistics();
        for (Session s : sessions) stats.add(s);
    }

    // ---------- backup / recuperação ----------
    private File latestBackup() {
        if (backupDir == null) return null;
        File[] fs = backupDir.listFiles();
        if (fs == null) return null;
        Arrays.sort(fs);
        for (int i = fs.length - 1; i >= 0; i--) if (fs[i].isDirectory()) return fs[i];
        return null;
    }

    private void copyIfExists(File src, File dst) {
        try {
            if (src.exists()) Files.copy(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {}
    }

    /** Cria uma pasta de backup datada com os quatro arquivos e remove backups antigos. */
    public synchronized String backupNow() {
        if (dir == null) return "Armazenamento indisponível.";
        if (!fSettings().exists() && !fSessions().exists() && !fStats().exists()) return "Nada para salvar em backup.";
        String ts = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
        File b = new File(backupDir, ts);
        b.mkdirs();
        copyIfExists(fSettings(), new File(b, "settings.json"));
        copyIfExists(fStats(), new File(b, "statistics.json"));
        copyIfExists(fSessions(), new File(b, "sessions.json"));
        copyIfExists(fRecords(), new File(b, "records.json"));
        File[] fs = backupDir.listFiles();
        if (fs != null && fs.length > MAX_BACKUPS) {
            Arrays.sort(fs);
            for (int i = 0; i < fs.length - MAX_BACKUPS; i++) deleteDir(fs[i]);
        }
        status = "Backup criado: backups/" + ts;
        return status;
    }

    private void deleteDir(File d) {
        File[] c = d.listFiles();
        if (c != null) for (File x : c) deleteDir(x);
        d.delete();
    }

    /** Restaura os arquivos do backup mais recente e recarrega. */
    public synchronized String restoreLatest() {
        File b = latestBackup();
        if (b == null) return "Nenhum backup encontrado.";
        copyIfExists(new File(b, "settings.json"), fSettings());
        copyIfExists(new File(b, "statistics.json"), fStats());
        copyIfExists(new File(b, "sessions.json"), fSessions());
        copyIfExists(new File(b, "records.json"), fRecords());
        loadFiles();
        status = "Backup restaurado: " + b.getName();
        return status;
    }

    // ---------- exportação / importação ----------
    public synchronized String export() {
        if (dir == null) return "Armazenamento indisponível.";
        Bundle bd = new Bundle();
        bd.settings = settings;
        bd.statistics = stats;
        bd.sessions = new ArrayList<Session>(sessions);
        bd.records = records;
        String ts = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
        File f = new File(exportDir, "mmt-export-" + ts + ".json");
        write(f, gson.toJson(bd));
        status = "Exportado: export/" + f.getName();
        return status;
    }

    /** Importa export/import.json (ou o export mais recente), mesclando sessões e recordes. */
    public synchronized String importData() {
        if (dir == null) return "Armazenamento indisponível.";
        File f = new File(exportDir, "import.json");
        if (!f.exists()) {
            File[] fs = exportDir.listFiles();
            if (fs != null) {
                Arrays.sort(fs);
                for (int i = fs.length - 1; i >= 0; i--) {
                    if (fs[i].getName().startsWith("mmt-export-") && fs[i].getName().endsWith(".json")) { f = fs[i]; break; }
                }
            }
        }
        if (!f.exists()) return "Coloque um arquivo em config/musclememorytrainer/export/import.json";
        Bundle bd = parse(f, Bundle.class);
        if (bd == null || bd.sessions == null) return "Arquivo de importação inválido: " + f.getName();
        backupNow();
        java.util.Set<String> ids = new java.util.HashSet<String>();
        for (Session s : sessions) ids.add(s.id);
        int added = 0;
        for (Session s : bd.sessions) {
            if (s.id != null && ids.add(s.id)) {
                if (s.metrics == null) s.metrics = new LinkedHashMap<String, Double>();
                sessions.add(s);
                added++;
            }
        }
        java.util.Collections.sort(sessions, new java.util.Comparator<Session>() {
            public int compare(Session a, Session b) { return Long.compare(a.timestamp, b.timestamp); }
        });
        if (bd.records != null) {
            for (Map.Entry<String, RecordEntry> e : bd.records.entrySet()) {
                RecordEntry old = records.get(e.getKey());
                RecordEntry n = e.getValue();
                boolean low = Indicators.lowerIsBetter(n.metric == null ? "" : n.metric);
                if (old == null || (low ? n.value < old.value : n.value > old.value)) records.put(e.getKey(), n);
            }
        }
        rebuildStats();
        saveAll();
        status = "Importadas " + added + " sessões de " + f.getName() + " (configurações locais mantidas).";
        return status;
    }

    public String today() { return Fmt.day(System.currentTimeMillis()); }
}
