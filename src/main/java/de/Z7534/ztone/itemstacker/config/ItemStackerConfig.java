package de.Z7534.ztone.itemstacker.config;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.util.ConfigUtil;
import de.Z7534.ztone.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class ItemStackerConfig {

    public static final int CURRENT_CONFIG_VERSION = 2;

    private final Ztone plugin;
    private YamlConfiguration cfg;

    private double mergeRadius = 3.5;
    private int maxStackSize = -1;
    private int mergeIntervalTicks = 20;
    private boolean resetDespawnTimerOnMerge = true;
    private boolean resetDespawnTimerOnPickup = true;

    private boolean displayEnabled = true;
    private int displayMinAmount = 2;
    private String displayFormat = "<gold><bold>{amount}x</bold></gold> <white>{item}</white>";
    private boolean displaySmallCaps = true;

    private final Set<String> disabledWorlds = new HashSet<>();
    private final Set<Material> blacklist = EnumSet.noneOf(Material.class);

    public ItemStackerConfig(Ztone plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "itemstacker/config.yml");
        if (file.exists()) {
            try {
                YamlConfiguration existing = YamlConfiguration.loadConfiguration(file);
                if (migrateConfig(existing)) {
                    try {
                        existing.setComments("reset-despawn-timer-on-merge", List.of(
                                "Ob der Vanilla-Despawn-Timer (5 Minuten) bei jedem Zusammenfassen",
                                "(Aufsammeln weiterer Items in den Stack) zurueckgesetzt werden soll.",
                                "true = Empfohlen: Solange neue Items dazukommen, despawnt der Stack nicht."
                        ));
                    } catch (Throwable ignored) {
                    }
                    existing.save(file);
                    plugin.getLogger().info("[ItemStacker] Konfiguration auf Version " + CURRENT_CONFIG_VERSION
                            + " migriert: reset-despawn-timer-on-merge wurde aktiviert.");
                }
            } catch (Exception e) {
                plugin.getLogger().warning("[ItemStacker] Konnte bestehende config.yml nicht migrieren: " + e.getMessage());
            }
        }
        this.cfg = ConfigUtil.loadAndSync(plugin, file, "itemstacker/config.yml");

        this.mergeRadius = Math.max(0.5, Math.min(32.0, cfg.getDouble("merge-radius", 3.5)));
        this.maxStackSize = cfg.getInt("max-stack-size", -1);
        this.mergeIntervalTicks = Math.max(0, cfg.getInt("merge-interval-ticks", 20));
        this.resetDespawnTimerOnMerge = cfg.getBoolean("reset-despawn-timer-on-merge", true);
        this.resetDespawnTimerOnPickup = cfg.getBoolean("reset-despawn-timer-on-pickup", true);

        this.displayEnabled = cfg.getBoolean("display.enabled", true);
        this.displayMinAmount = Math.max(1, cfg.getInt("display.min-amount", 2));
        this.displayFormat = cfg.getString("display.format", "<gold><bold>{amount}x</bold></gold> <white>{item}</white>");
        this.displaySmallCaps = cfg.getBoolean("display.small-caps", true);

        this.disabledWorlds.clear();
        for (String world : cfg.getStringList("disabled-worlds")) {
            if (world != null && !world.isBlank()) {
                this.disabledWorlds.add(world.trim().toLowerCase(Locale.ROOT));
            }
        }

        this.blacklist.clear();
        for (String matName : cfg.getStringList("blacklist")) {
            if (matName == null || matName.isBlank()) continue;
            Material mat = Material.matchMaterial(matName.trim());
            if (mat != null) {
                this.blacklist.add(mat);
            } else {
                plugin.getLogger().warning("[ItemStacker] Unbekanntes Material in blacklist: " + matName);
            }
        }
    }

    public double getMergeRadius() {
        return mergeRadius;
    }

    public int getMaxStackSize() {
        return maxStackSize;
    }

    public boolean isUnlimited() {
        return maxStackSize <= 0;
    }

    public int getMergeIntervalTicks() {
        return mergeIntervalTicks;
    }

    /**
     * Migrates legacy v1 ItemStacker configs once so existing installations receive
     * reset-despawn-timer-on-merge: true automatically while preserving later admin changes.
     */
    public static boolean migrateConfig(YamlConfiguration config) {
        if (config == null) {
            return false;
        }
        int version = config.getInt("config-version", 1);
        if (version >= CURRENT_CONFIG_VERSION) {
            return false;
        }
        if (!config.contains("reset-despawn-timer-on-merge", true)
                || !config.getBoolean("reset-despawn-timer-on-merge", false)) {
            config.set("reset-despawn-timer-on-merge", true);
        }
        if (!config.contains("reset-despawn-timer-on-pickup", true)) {
            config.set("reset-despawn-timer-on-pickup", true);
        }
        config.set("config-version", CURRENT_CONFIG_VERSION);
        return true;
    }

    public boolean isResetDespawnTimerOnMerge() {
        return resetDespawnTimerOnMerge;
    }

    public boolean isResetDespawnTimerOnPickup() {
        return resetDespawnTimerOnPickup;
    }

    public boolean isDisplayEnabled() {
        return displayEnabled;
    }

    public int getDisplayMinAmount() {
        return displayMinAmount;
    }

    public String getDisplayFormat() {
        return displayFormat;
    }

    public boolean isDisplaySmallCaps() {
        return displaySmallCaps;
    }

    public boolean isWorldDisabled(String worldName) {
        if (worldName == null) return true;
        return disabledWorlds.contains(worldName.toLowerCase(Locale.ROOT));
    }

    public boolean isBlacklisted(Material material) {
        return material == null || material == Material.AIR || blacklist.contains(material);
    }

    public Component getMessage(String key) {
        return getMessage(key, Map.of());
    }

    public Component getMessage(String key, Map<String, String> placeholders) {
        String prefix = cfg != null
                ? cfg.getString("messages.prefix", "<gradient:#FFB75E:#ED8F03><bold>ɪᴛᴇᴍꜱᴛᴀᴄᴋᴇʀ</bold></gradient> <dark_gray>»</dark_gray>")
                : "<gradient:#FFB75E:#ED8F03><bold>ɪᴛᴇᴍꜱᴛᴀᴄᴋᴇʀ</bold></gradient> <dark_gray>»</dark_gray>";
        String raw = cfg != null ? cfg.getString("messages." + key, "") : "";
        raw = raw.replace("{prefix}", prefix);
        if (placeholders == null || placeholders.isEmpty()) {
            return Text.line(raw);
        }
        return Text.line(raw, placeholders);
    }
}
