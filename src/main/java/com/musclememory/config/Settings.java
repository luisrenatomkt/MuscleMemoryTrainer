package com.musclememory.config;

import java.util.HashMap;
import java.util.Map;

/** Configurações persistidas em settings.json. Menu e HUD têm chaves independentes. */
public class Settings {
    public boolean menuEnabled = true;
    public boolean hudEnabled = true;
    public boolean matchAutoStart = false;

    public int hudX = 6;
    public int hudY = 6;
    public float hudScale = 1.0f;
    public float hudAlpha = 0.6f;
    public boolean showExercise = true;
    public boolean showTime = true;
    public boolean showReps = true;
    public boolean showAccuracy = true;
    public boolean showReaction = true;
    public boolean showStreak = true;
    public boolean showProgress = true;

    /** Slots da hotbar (0-8) usados nos exercícios de sopa. */
    public int swordSlot = 0;
    public int soupSlot = 1;

    public Map<String, ModuleConfig> modules = new HashMap<String, ModuleConfig>();

    public ModuleConfig cfg(String module) {
        if (modules == null) modules = new HashMap<String, ModuleConfig>();
        ModuleConfig c = modules.get(module);
        if (c == null) {
            c = new ModuleConfig();
            modules.put(module, c);
        }
        return c;
    }

    public static class ModuleConfig {
        public int exercise = 0;
        public int difficulty = 1;
        public int reps = 20;
        public int duration = 60;
        public int objective = 0;
        public int type = 0;
    }
}
