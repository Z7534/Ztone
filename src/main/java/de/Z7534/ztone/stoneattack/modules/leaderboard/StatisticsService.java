package de.Z7534.ztone.stoneattack.modules.leaderboard;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.Z7534.ztone.stoneattack.Stoneattack;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class StatisticsService {

    private final Stoneattack plugin;
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    public StatisticsService(Stoneattack plugin) {
        this.plugin = plugin;
    }

    public void resetWarnings() {
        warned.clear();
    }

    public Path resolveStatsDirectory() {
        List<World> worlds = Bukkit.getWorlds();
        if (worlds.isEmpty()) {
            return null;
        }
        Path primary = Path.of(worlds.get(0).getWorldFolder().getAbsolutePath(), "stats");
        if (Files.isDirectory(primary)) {
            return primary;
        }
        for (World world : worlds) {
            Path candidate = Path.of(world.getWorldFolder().getAbsolutePath(), "stats");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return primary;
    }

    public boolean hasDirectPeriodPlaceholder(LeaderboardType type, TimePeriod period) {
        if (period == TimePeriod.GLOBAL) {
            return false;
        }
        return configuredPlaceholder(type, period) != null;
    }

    public boolean isStoneSmpCorePlaytime(LeaderboardType type, TimePeriod period) {
        if (type != LeaderboardType.PLAYTIME) {
            return false;
        }
        String ph = configuredPlaceholder(type, period);
        return ph != null && ph.toLowerCase(Locale.ROOT).startsWith("%stonesmpcore_playtime");
    }

    public String getSourceFingerprint(LeaderboardType type) {
        String ph = configuredPlaceholder(type, TimePeriod.GLOBAL);
        if (ph != null) {
            if (type == LeaderboardType.PLAYTIME) {
                String unit = PlaceholderValueSource.resolveUnit(ph, configuredPlaytimeUnit(TimePeriod.GLOBAL));
                return "papi:" + ph.toLowerCase(Locale.ROOT) + ":" + unit;
            }
            return "papi:" + ph.toLowerCase(Locale.ROOT);
        }
        if (type == LeaderboardType.MONEY) {
            return "vault";
        }
        return "vanilla";
    }

    public Map<UUID, Double> collectOnlineValues(LeaderboardType type) {
        Map<UUID, Double> result = new HashMap<>();
        String placeholder = configuredPlaceholder(type, TimePeriod.GLOBAL);
        if (placeholder != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                double val = readPlaceholderValue(player, type, TimePeriod.GLOBAL, placeholder);
                if (!Double.isNaN(val)) {
                    result.put(player.getUniqueId(), val);
                }
            }
            return result;
        }
        if (type == LeaderboardType.MONEY) {
            Economy economy = plugin.getEconomy();
            if (economy == null) {
                return result;
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                try {
                    result.put(player.getUniqueId(), Math.max(0.0, economy.getBalance(player)));
                } catch (Throwable t) {
                    warnOnce("money-online", "Fehler beim Lesen des Kontostands (online): " + t.getMessage());
                }
            }
            return result;
        }

        Statistic statistic = toBukkitStatistic(type);
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                result.put(player.getUniqueId(), (double) player.getStatistic(statistic));
            } catch (Throwable ignored) {}
        }
        return result;
    }

    public Map<UUID, Double> collectOnlinePeriodValues(LeaderboardType type, TimePeriod period) {
        Map<UUID, Double> result = new HashMap<>();
        if (period == TimePeriod.GLOBAL) {
            return collectOnlineValues(type);
        }
        String placeholder = configuredPlaceholder(type, period);
        if (placeholder == null) {
            return result;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            double val = readPlaceholderValue(player, type, period, placeholder);
            if (!Double.isNaN(val)) {
                result.put(player.getUniqueId(), val);
            }
        }
        return result;
    }

    public double collectSingleOnlineValue(Player player, LeaderboardType type) {
        String placeholder = configuredPlaceholder(type, TimePeriod.GLOBAL);
        if (placeholder != null) {
            return readPlaceholderValue(player, type, TimePeriod.GLOBAL, placeholder);
        }
        if (type == LeaderboardType.MONEY) {
            Economy economy = plugin.getEconomy();
            if (economy == null) {
                return Double.NaN;
            }
            try {
                return Math.max(0.0, economy.getBalance(player));
            } catch (Throwable t) {
                return Double.NaN;
            }
        }
        try {
            return player.getStatistic(toBukkitStatistic(type));
        } catch (Throwable t) {
            return Double.NaN;
        }
    }

    public double readOfflineValue(OfflinePlayer offlinePlayer, LeaderboardType type, Path statsDir) {
        String placeholder = configuredPlaceholder(type, TimePeriod.GLOBAL);
        if (placeholder != null) {
            return readPlaceholderValue(offlinePlayer, type, TimePeriod.GLOBAL, placeholder);
        }
        if (type == LeaderboardType.MONEY) {
            Economy economy = plugin.getEconomy();
            if (economy == null) {
                return Double.NaN;
            }
            try {
                return Math.max(0.0, economy.getBalance(offlinePlayer));
            } catch (Throwable t) {
                warnOnce("money-offline", "Fehler beim Lesen eines Offline-Kontostands: " + t.getMessage());
                return Double.NaN;
            }
        }
        return readFromStatsJson(offlinePlayer.getUniqueId(), type, statsDir);
    }

    public double readOfflinePeriodValue(OfflinePlayer offlinePlayer, LeaderboardType type, TimePeriod period) {
        if (period == TimePeriod.GLOBAL) {
            return Double.NaN;
        }
        String placeholder = configuredPlaceholder(type, period);
        if (placeholder == null) {
            return Double.NaN;
        }
        return readPlaceholderValue(offlinePlayer, type, period, placeholder);
    }

    public Map<String, Double> readStoneSmpCoreTopListFallback(TimePeriod period, int maxEntries) {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return Map.of();
        }
        try {
            return PlaceholderValueSource.readStoneSmpCoreTopList(period, maxEntries);
        } catch (Throwable t) {
            return Map.of();
        }
    }

    private String configuredPlaceholder(LeaderboardType type, TimePeriod period) {
        String key = switch (period) {
            case GLOBAL -> "leaderboard.value-placeholders." + type.key() + ".placeholder";
            case WEEK -> "leaderboard.value-placeholders." + type.key() + ".week-placeholder";
            case MONTH -> "leaderboard.value-placeholders." + type.key() + ".month-placeholder";
        };
        String raw = plugin.getConfigManager().get().getString(key, "");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            warnOnce("papi-missing:" + type.key() + ":" + period.key(),
                    "Fuer das Leaderboard '" + type.key() + "' (" + period.key()
                            + ") ist ein Platzhalter eingetragen, aber PlaceholderAPI ist nicht installiert - es wird die normale Quelle verwendet.");
            return null;
        }
        if (!PlaceholderValueSource.isExpansionAvailable(trimmed)) {
            warnOnce("papi-expansion:" + type.key() + ":" + period.key() + ":" + trimmed,
                    "Platzhalter-Expansion fuer '" + trimmed + "' (Leaderboard '" + type.key() + "', " + period.key()
                            + ") ist nicht registriert - es wird voruebergehend die normale Quelle verwendet.");
            return null;
        }
        return trimmed;
    }

    private String configuredPlaytimeUnit(TimePeriod period) {
        var cfg = plugin.getConfigManager().get();
        String baseUnit = cfg.getString("leaderboard.value-placeholders.playtime.unit", "auto");
        if (period == TimePeriod.GLOBAL) {
            return baseUnit;
        }
        String periodKey = period == TimePeriod.WEEK
                ? "leaderboard.value-placeholders.playtime.week-unit"
                : "leaderboard.value-placeholders.playtime.month-unit";
        String periodUnit = cfg.getString(periodKey, "");
        if (periodUnit != null && !periodUnit.isBlank()) {
            return periodUnit;
        }
        return "auto";
    }

    private double readPlaceholderValue(OfflinePlayer player, LeaderboardType type, TimePeriod period, String placeholder) {
        double value;
        try {
            if (type == LeaderboardType.PLAYTIME) {
                String configuredUnit = configuredPlaytimeUnit(period);
                checkUnitMismatch(placeholder, configuredUnit, period);
                value = PlaceholderValueSource.readPlaytimeTicks(player, placeholder, configuredUnit);
            } else {
                value = PlaceholderValueSource.read(player, placeholder);
            }
        } catch (Throwable e) {
            warnOnce("papi-error:" + type.key() + ":" + period.key(),
                    "Platzhalter " + placeholder + " (Leaderboard '" + type.key() + "', " + period.key()
                            + ") warf einen Fehler: " + e);
            return Double.NaN;
        }
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return Double.NaN;
        }
        return Math.max(0.0, value);
    }

    private void checkUnitMismatch(String placeholder, String configuredUnit, TimePeriod period) {
        if (configuredUnit == null || configuredUnit.isBlank() || configuredUnit.trim().equalsIgnoreCase("auto")) {
            return;
        }
        String detected = PlaceholderValueSource.detectUnitFromName(placeholder);
        if (detected != null && !detected.equalsIgnoreCase(configuredUnit.trim())) {
            warnOnce("unit-mismatch:" + period.key() + ":" + placeholder + ":" + configuredUnit,
                    "[Leaderboard] ACHTUNG: Platzhalter '" + placeholder + "' (" + period.key()
                            + ") deutet auf Einheit '" + detected + "' hin, in der config.yml steht aber '"
                            + configuredUnit + "'. Tipp: Einheit auf \"auto\" oder \"" + detected + "\" stellen!");
        }
    }

    private void warnOnce(String key, String message) {
        if (warned.add(key)) {
            plugin.getLogger().warning(message);
        }
    }

    private double readFromStatsJson(UUID uuid, LeaderboardType type, Path statsDir) {
        if (!plugin.getConfigManager().get().getBoolean("leaderboard.statistics-fallback-to-json", true)) {
            return Double.NaN;
        }
        if (statsDir == null) {
            return Double.NaN;
        }
        Path statsFile = statsDir.resolve(uuid + ".json");
        if (!Files.exists(statsFile)) {
            return Files.isDirectory(statsDir) ? 0.0 : Double.NaN;
        }
        try (FileReader reader = new FileReader(statsFile.toFile())) {
            var parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                return Double.NaN;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonObject stats = root.getAsJsonObject("stats");
            if (stats == null) {
                return 0.0;
            }
            JsonObject custom = stats.getAsJsonObject("minecraft:custom");
            if (custom == null) {
                return 0.0;
            }
            String key = switch (type) {
                case PLAYTIME -> "minecraft:play_time";
                case KILLS -> "minecraft:player_kills";
                case DEATHS -> "minecraft:deaths";
                case MONEY -> throw new IllegalStateException("Money wird nicht aus stats.json gelesen");
            };
            if (custom.has(key)) {
                return Math.max(0.0, custom.get(key).getAsLong());
            }
            return 0.0;
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().fine("Konnte stats.json fuer " + uuid + " nicht lesen: " + e.getMessage());
            return Double.NaN;
        }
    }

    private Statistic toBukkitStatistic(LeaderboardType type) {
        return switch (type) {
            case PLAYTIME -> Statistic.PLAY_ONE_MINUTE;
            case KILLS -> Statistic.PLAYER_KILLS;
            case DEATHS -> Statistic.DEATHS;
            default -> throw new IllegalArgumentException("Kein Bukkit-Statistic fuer " + type);
        };
    }
}
