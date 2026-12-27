package de.Z7534.ztone.claims.config;

import de.Z7534.ztone.util.ConfigUtil;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class ConfigManager {

    private final JavaPlugin plugin;
    private FileConfiguration cfg;
    private FileConfiguration messages;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File folder = new File(plugin.getDataFolder(), "claims");
        if (!folder.exists()) folder.mkdirs();
        File configFile = new File(folder, "config.yml");
        this.cfg = ConfigUtil.loadAndSync(plugin, configFile, "claims/config.yml");
        File messagesFile = new File(folder, "messages.yml");
        this.messages = ConfigUtil.loadAndSync(plugin, messagesFile, "claims/messages.yml");
    }

    public void reload() {
        load();
    }

    public String databaseFile() {
        return cfg.getString("database.file", "claims.db");
    }

    public boolean autoMigrateLegacyDb() {
        return cfg.getBoolean("database.auto-migrate-legacy-db", false);
    }

    public boolean spawnProtectionEnabled() {
        return cfg.getBoolean("spawn-protection.enabled", true);
    }

    public String spawnWorld() {
        return cfg.getString("spawn-protection.world", "world");
    }

    public double spawnX() {
        return cfg.getDouble("spawn-protection.x", 0);
    }

    public double spawnY() {
        return cfg.getDouble("spawn-protection.y", 64);
    }

    public double spawnZ() {
        return cfg.getDouble("spawn-protection.z", 0);
    }

    public double spawnRadius() {
        return cfg.getDouble("spawn-protection.radius", 100);
    }

    public boolean endProtectionEnabled() {
        return cfg.getBoolean("end-protection.enabled", true);
    }

    public String endProtectionWorld() {
        return cfg.getString("end-protection.world", "world_the_end");
    }

    public double endProtectionX() {
        return cfg.getDouble("end-protection.x", 0.0);
    }

    public double endProtectionY() {
        return cfg.getDouble("end-protection.y", 65.0);
    }

    public double endProtectionZ() {
        return cfg.getDouble("end-protection.z", 0.0);
    }

    public double endProtectionRadius() {
        return cfg.getDouble("end-protection.radius", 100.0);
    }

    public boolean dimensionEnabled(String world) {
        return cfg.getBoolean("dimensions." + world, true);
    }

    public int afkTimeoutSeconds() {
        return cfg.getInt("afk.timeout-seconds", 120);
    }

    public int awardIntervalMinutes() {
        return Math.max(1, cfg.getInt("claims.award-interval-minutes", 120));
    }

    public int awardAmount() {
        return Math.max(1, cfg.getInt("claims.award-amount", 1));
    }

    public int renameInputTimeSeconds() {
        return cfg.getInt("rename.input-time-seconds", 30);
    }

    public int renameMinLength() {
        return cfg.getInt("rename.min-length", 3);
    }

    public int renameMaxLength() {
        return cfg.getInt("rename.max-length", 32);
    }

    public String renameForbiddenCharacters() {
        return cfg.getString("rename.forbidden-characters", "");
    }

    public int searchInputTimeSeconds() {
        return cfg.getInt("search.input-time-seconds", 30);
    }

    public int banSafeSpotRadius() {
        return cfg.getInt("ban.safe-spot-search-radius", 50);
    }

    public int particleRenderRadiusChunks() {
        return cfg.getInt("particles.render-radius-chunks", 4);
    }

    public int particleUpdateIntervalTicks() {
        return Math.max(5, cfg.getInt("particles.update-interval-ticks", 8));
    }

    public int particlePointsPerChunkEdge() {
        return cfg.getInt("particles.points-per-chunk-edge", 16);
    }

    public String ownClaimColor() {
        return cfg.getString("particles.own-claim-color", "#00FF33");
    }

    public String trustedClaimColor() {
        return cfg.getString("particles.trusted-claim-color", "#3399FF");
    }

    public String foreignClaimColor() {
        return cfg.getString("particles.foreign-claim-color", "#FF3333");
    }

    public String itemModel(String key) {
        return cfg.getString("item-models." + key, "");
    }

    public int explosionClaimBorderRadius() {
        return Math.max(0, cfg.getInt("explosions.claim-border-radius", 5));
    }

    public boolean disableEntityCrammingInClaims() {
        return cfg.getBoolean("entity-cramming.disable-in-claims", true);
    }

    public FileConfiguration getConfig() {
        return cfg;
    }

    public void saveConfig() {
        plugin.saveConfig();
    }

    public String message(String key) {
        String value = messages.getString(key);
        if (value != null) {
            return value;
        }
        if ("end-protected".equals(key)) {
            return messages.getString("spawn-protected", "<red>\u026a\u0274 \u1d05\u026a\u1d07\ua731\u1d07\u1d0d \u0299\u1d07\u0280\u1d07\u026a\u1d04\u029c \u1d0b\u1d00\u0274\u0274 \u0274\u026a\u1d04\u029c\u1d1b \u0262\u1d07\u1d04\u029f\u1d00\u026a\u1d0d\u1d1b \u1d21\u1d07\u0280\u1d05\u1d07\u0274.</red>");
        }
        if ("worldguard-protected".equals(key)) {
            return messages.getString("worldguard-protected", "<red>\u026a\u0274 \u1d05\u026a\u1d07\ua731\u1d07\u1d0d \u1d21\u1d0f\u0280\u029f\u1d05\u0262\u1d1c\u1d00\u0280\u1d05-\u0280\u1d07\u0262\u026a\u1d0f\u0274 \u1d0b\u1d00\u0274\u0274 \u0274\u026a\u1d04\u029c\u1d1b \u0262\u1d07\u1d04\u029f\u1d00\u026a\u1d0d\u1d1b \u1d21\u1d07\u0280\u1d05\u1d07\u0274.</red>");
        }
        if ("highteam-unclaim-denied".equals(key)) {
            return "<red>ᴅɪᴇꜱᴇʀ ᴄʟᴀɪᴍ ɢᴇʜöʀᴛ ᴅᴇᴍ ʜɪɢʜᴛᴇᴀᴍ! ɴᴜʀ ᴏᴘ-ꜱᴘɪᴇʟᴇʀ ᴏᴅᴇʀ ꜱᴘɪᴇʟᴇʀ ᴍɪᴛ *-ʀᴇᴄʜᴛᴇɴ ᴋöɴɴᴇɴ ɪʜɴ ᴜɴᴄʟᴀɪᴍᴇɴ.";
        }
        return "<red>Fehlende Nachricht: " + key;
    }

    public String prefix() {
        return messages.getString("prefix", "");
    }

    public boolean bypassIgnoresClaimLimit() {
        return cfg.getBoolean("claims.bypass-ignores-limit", false);
    }

    public int payConfirmSeconds() {
        return Math.max(1, cfg.getInt("pay.confirm-seconds", 15));
    }

    public int payMaxAmount() {
        return Math.max(1, cfg.getInt("pay.max-amount", 1000));
    }

    public boolean inactivityCleanupEnabled() {
        return cfg.getBoolean("inactivity-cleanup.enabled", true);
    }

    public double inactivityCleanupDays() {
        return parsePositiveDouble(cfg, "inactivity-cleanup.days",
                de.Z7534.ztone.claims.manager.ClaimInactivityManager.DEFAULT_THRESHOLD_DAYS,
                de.Z7534.ztone.claims.manager.ClaimInactivityManager.MIN_THRESHOLD_DAYS);
    }

    public double inactivityCleanupCheckIntervalMinutes() {
        return parsePositiveDouble(cfg, "inactivity-cleanup.check-interval-minutes",
                de.Z7534.ztone.claims.manager.ClaimInactivityManager.DEFAULT_CHECK_INTERVAL_MINUTES,
                de.Z7534.ztone.claims.manager.ClaimInactivityManager.MIN_CHECK_INTERVAL_MINUTES);
    }

    public static double parsePositiveDouble(FileConfiguration config, String path, double defaultValue, double minValue) {
        if (config == null || !config.contains(path)) {
            return defaultValue;
        }
        Object raw = config.get(path);
        double parsed;
        if (raw instanceof Number n) {
            parsed = n.doubleValue();
        } else if (raw instanceof String s) {
            try {
                parsed = Double.parseDouble(s.trim().replace(',', '.'));
            } catch (NumberFormatException ex) {
                return defaultValue;
            }
        } else {
            return defaultValue;
        }
        if (!Double.isFinite(parsed) || parsed <= 0.0) {
            return defaultValue;
        }
        return Math.max(minValue, parsed);
    }
}
