package de.Z7534.ztone.pvpmanager.hooks;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import org.bukkit.Bukkit;

public class HookManager {

    private final Pvpmanager plugin;

    private WorldGuardHook worldGuardHook;
    private ProtocolLibHook protocolLibHook;
    private PlaceholderApiHook placeholderApiHook;
    private final ThirdPartyHook tabHook;

    public HookManager(Pvpmanager plugin) {
        this.plugin = plugin;
        this.tabHook = new ThirdPartyHook(plugin, "TAB");
    }

    public void setupAll() {
        this.worldGuardHook = new WorldGuardHook(plugin);
        if (worldGuardHook.isAvailable()) {
            plugin.getLogger().info("WorldGuard gefunden - Hook aktiviert.");
        }
        this.protocolLibHook = new ProtocolLibHook();
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            this.placeholderApiHook = new PlaceholderApiHook(plugin);
            this.placeholderApiHook.register();
            plugin.getLogger().info("PlaceholderAPI gefunden - Platzhalter registriert.");
        }
        if (tabHook.isPresent()) {
            plugin.getLogger().info("TAB gefunden - Hook aktiv (TAB).");
        }
    }

    public WorldGuardHook worldGuard() {
        return worldGuardHook;
    }

    public ProtocolLibHook protocolLib() {
        return protocolLibHook;
    }

    public PlaceholderApiHook placeholderApi() {
        return placeholderApiHook;
    }

    public ThirdPartyHook tab() {
        return tabHook;
    }
}
