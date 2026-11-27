package com.musclememory.events;

import com.musclememory.analysis.MatchAnalyzer;
import com.musclememory.config.Settings;
import com.musclememory.storage.DataStore;
import com.musclememory.training.TrainingManager;
import com.musclememory.utils.Chat;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;

/** Comando de cliente /mmt (não é enviado ao servidor). */
public class MmtCommand extends CommandBase {
    @Override public String getCommandName() { return "mmt"; }
    @Override public String getCommandUsage(ICommandSender s) { return "/mmt <menu [on|off]|hud [on|off]|pause|stop|repeat|match>"; }
    @Override public int getRequiredPermissionLevel() { return 0; }
    @Override public boolean canCommandSenderUseCommand(ICommandSender s) { return true; }

    private static Boolean flag(String[] a) {
        if (a.length < 2) return null;
        return a[1].equalsIgnoreCase("on") ? Boolean.TRUE : (a[1].equalsIgnoreCase("off") ? Boolean.FALSE : null);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        Settings s = DataStore.get().settings;
        String c = args.length == 0 ? "menu" : args[0].toLowerCase();
        Boolean f = flag(args);
        if (c.equals("menu")) {
            if (f != null) {
                s.menuEnabled = f;
                DataStore.get().saveSettings();
                Chat.send("Menu " + (f ? "ativado" : "desativado") + ".");
            } else {
                FmlEvents.pendingMenu = true;
            }
        } else if (c.equals("hud")) {
            s.hudEnabled = f != null ? f : !s.hudEnabled;
            DataStore.get().saveSettings();
            Chat.send("HUD " + (s.hudEnabled ? "ativado" : "desativado") + ".");
        } else if (c.equals("pause")) {
            TrainingManager.get().togglePause();
        } else if (c.equals("stop")) {
            TrainingManager.get().stop();
        } else if (c.equals("repeat")) {
            TrainingManager.get().repeatLast();
        } else if (c.equals("match")) {
            MatchAnalyzer.get().toggle();
        } else {
            Chat.send(getCommandUsage(sender));
        }
    }
}
