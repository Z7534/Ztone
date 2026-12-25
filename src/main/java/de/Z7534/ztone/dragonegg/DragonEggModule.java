package de.Z7534.ztone.dragonegg;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.dragonegg.command.DragonEggCommand;
import de.Z7534.ztone.dragonegg.command.DragonQuestCommand;
import de.Z7534.ztone.dragonegg.config.DragonEggConfig;
import de.Z7534.ztone.dragonegg.listener.DragonEggListener;
import de.Z7534.ztone.dragonegg.manager.DragonEggBypassManager;
import de.Z7534.ztone.dragonegg.manager.DragonEggManager;
import de.Z7534.ztone.dragonegg.manager.DragonEggQuestManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;

public class DragonEggModule {

    private final Ztone plugin;
    private DragonEggConfig config;
    private DragonEggBypassManager bypassManager;
    private DragonEggManager manager;
    private DragonEggQuestManager questManager;
    private DragonEggListener listener;
    private DragonEggCommand command;
    private DragonQuestCommand questCommand;

    public DragonEggModule(Ztone plugin) {
        this.plugin = plugin;
    }

    public void onEnable() {
        this.config = new DragonEggConfig(plugin);
        this.config.load();

        this.bypassManager = new DragonEggBypassManager();
        for (Player online : Bukkit.getOnlinePlayers()) {
            bypassManager.handleJoin(online);
        }

        this.manager = new DragonEggManager(plugin, config, bypassManager);
        this.manager.start();
        this.manager.scanAllOnlinePlayers();

        this.questManager = new DragonEggQuestManager(plugin, config, manager, bypassManager);
        this.questManager.start();

        this.listener = new DragonEggListener(plugin, config, manager, bypassManager, questManager);
        Bukkit.getPluginManager().registerEvents(listener, plugin);

        this.command = new DragonEggCommand(plugin, config, manager, bypassManager, questManager);
        PluginCommand cmd = plugin.getCommand("dragonegg");
        if (cmd != null) {
            cmd.setExecutor(command);
            cmd.setTabCompleter(command);
        }

        this.questCommand = new DragonQuestCommand(config, manager, questManager);
        PluginCommand qCmd = plugin.getCommand("dragonquest");
        if (qCmd != null) {
            qCmd.setExecutor(questCommand);
            qCmd.setTabCompleter(questCommand);
        }

        plugin.getLogger().info("DragonEgg-Modul wurde aktiviert.");
    }

    public void onDisable() {
        if (questManager != null) {
            questManager.stop();
        }
        if (manager != null) {
            manager.stop();
        }
        if (bypassManager != null) {
            bypassManager.clear();
        }
        plugin.getLogger().info("DragonEgg-Modul wurde deaktiviert.");
    }

    public int reload() {
        DragonEggConfig.EggMatcherSnapshot previousMatcher = config != null ? config.createMatcherSnapshot() : null;
        if (config != null) {
            config.load();
        }
        int updated = 0;
        if (config != null && config.isFixedLore()) {
            if (manager != null) {
                updated += manager.syncAllOnlineAndWorldEggs(previousMatcher);
            }
            if (questManager != null) {
                updated += questManager.syncStoredEggs(previousMatcher);
            }
        }
        if (manager != null) {
            manager.scanAllOnlinePlayers();
        }
        return updated;
    }

    public DragonEggConfig getConfig() {
        return config;
    }

    public DragonEggBypassManager getBypassManager() {
        return bypassManager;
    }

    public DragonEggManager getManager() {
        return manager;
    }

    public DragonEggQuestManager getQuestManager() {
        return questManager;
    }
}
