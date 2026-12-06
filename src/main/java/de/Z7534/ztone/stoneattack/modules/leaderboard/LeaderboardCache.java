package de.Z7534.ztone.stoneattack.modules.leaderboard;

import de.Z7534.ztone.stoneattack.Stoneattack;
import de.Z7534.ztone.stoneattack.data.dao.SnapshotDao;
import de.Z7534.ztone.stoneattack.data.model.SnapshotRecord;
import de.Z7534.ztone.stoneattack.util.FormatUtil;
import de.Z7534.ztone.stoneattack.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class LeaderboardCache {

    private final Stoneattack plugin;
    private final StatisticsService statisticsService;
    private final PeriodResetManager periodResetManager;
    private final ExclusionService exclusionService;

    private volatile Map<LeaderboardType, Map<TimePeriod, List<LeaderboardEntry>>> data = new EnumMap<>(LeaderboardType.class);
    private volatile Map<LeaderboardType, Map<TimePeriod, Map<UUID, Integer>>> ranks = new EnumMap<>(LeaderboardType.class);
    private volatile Map<LeaderboardType, Map<TimePeriod, Map<UUID, LeaderboardEntry>>> entryByUuid = new EnumMap<>(LeaderboardType.class);
    private volatile Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> baseValues = new EnumMap<>(LeaderboardType.class);
    private volatile Map<LeaderboardType, Map<TimePeriod, Boolean>> directPeriodActive = new EnumMap<>(LeaderboardType.class);

    private final AtomicLong version = new AtomicLong();
    private final AtomicBoolean refreshInProgress = new AtomicBoolean(false);
    private final AtomicBoolean liveRefreshInProgress = new AtomicBoolean(false);
    private final AtomicBoolean refreshPending = new AtomicBoolean(false);

    private BukkitTask refreshTask;
    private BukkitTask startupFollowUpTask;
    private BukkitTask liveTask;

    public LeaderboardCache(Stoneattack plugin, StatisticsService statisticsService,
                            PeriodResetManager periodResetManager, ExclusionService exclusionService) {
        this.plugin = plugin;
        this.statisticsService = statisticsService;
        this.periodResetManager = periodResetManager;
        this.exclusionService = exclusionService;
    }

    public void start() {
        long intervalTicks = plugin.getConfigManager().get().getLong("leaderboard.cache-refresh-interval-seconds", 60) * 20L;
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin.getPlugin(), this::triggerRefresh, 40L, Math.max(20L, intervalTicks));

        startupFollowUpTask = Bukkit.getScheduler().runTaskLater(plugin.getPlugin(), this::triggerRefresh, 200L);

        long liveTicks = Math.max(1L, plugin.getConfigManager().get()
                .getLong("leaderboard.live-refresh-interval-seconds", 3)) * 20L;
        liveTask = Bukkit.getScheduler().runTaskTimer(plugin.getPlugin(), this::triggerLiveRefresh, 60L, liveTicks);
    }

    public void stop() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        if (startupFollowUpTask != null) {
            startupFollowUpTask.cancel();
            startupFollowUpTask = null;
        }
        if (liveTask != null) {
            liveTask.cancel();
            liveTask = null;
        }
    }

    public void forceRefresh() {
        version.incrementAndGet();
        if (Bukkit.isPrimaryThread()) {
            triggerRefresh();
        } else {
            Bukkit.getScheduler().runTask(plugin.getPlugin(), this::triggerRefresh);
        }
    }

    public void resetPeriodsAsync(List<TimePeriod> periods, Runnable onCompleteMainThread) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin.getPlugin(), () -> {
            try {
                for (TimePeriod period : periods) {
                    if (period != null && period != TimePeriod.GLOBAL) {
                        periodResetManager.manualReset(period);
                    }
                }
                Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> currentBases = this.baseValues;
                if (currentBases != null) {
                    for (Map<TimePeriod, Map<UUID, Double>> perType : currentBases.values()) {
                        for (TimePeriod period : periods) {
                            Map<UUID, Double> map = perType.get(period);
                            if (map != null) {
                                map.clear();
                            }
                        }
                    }
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Fehler beim Zuruecksetzen der Leaderboards: " + e.getMessage());
            }
            Bukkit.getScheduler().runTask(plugin.getPlugin(), () -> {
                forceRefresh();
                if (onCompleteMainThread != null) {
                    onCompleteMainThread.run();
                }
            });
        });
    }

    public long getVersion() {
        return version.get();
    }

    public void onPlayerJoin(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        long firstPlayed = player.getFirstPlayed();
        Map<LeaderboardType, Double> currentValues = new EnumMap<>(LeaderboardType.class);
        for (LeaderboardType type : activeTypes()) {
            double val = statisticsService.collectSingleOnlineValue(player, type);
            if (!Double.isNaN(val)) {
                currentValues.put(type, val);
            }
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin.getPlugin(), () -> {
            try {
                periodResetManager.getSnapshotDao().upsertPlayersBatch(Map.of(uuid, name));
                for (Map.Entry<LeaderboardType, Double> entry : currentValues.entrySet()) {
                    LeaderboardType type = entry.getKey();
                    Map<TimePeriod, Double> ensured = periodResetManager.ensureBaselinesForPlayer(
                            type, uuid, name, entry.getValue(), firstPlayed);
                    updateInMemoryBases(type, uuid, ensured);
                }
            } catch (Exception e) {
                plugin.getLogger().fine("Fehler beim Initialisieren des Spielers " + name + ": " + e.getMessage());
            }
        });
    }

    public void onPlayerQuit(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        long firstPlayed = player.getFirstPlayed();
        Map<LeaderboardType, Double> globalValues = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Double>> directValues = new EnumMap<>(LeaderboardType.class);
        for (LeaderboardType type : activeTypes()) {
            double val = statisticsService.collectSingleOnlineValue(player, type);
            if (!Double.isNaN(val)) {
                globalValues.put(type, val);
            }
            for (TimePeriod period : new TimePeriod[]{TimePeriod.MONTH, TimePeriod.WEEK}) {
                if (statisticsService.hasDirectPeriodPlaceholder(type, period)) {
                    double pv = statisticsService.readOfflinePeriodValue(player, type, period);
                    if (!Double.isNaN(pv)) {
                        directValues.computeIfAbsent(type, k -> new EnumMap<>(TimePeriod.class)).put(period, pv);
                    }
                }
            }
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin.getPlugin(), () -> {
            try {
                persistSinglePlayerState(uuid, name, firstPlayed, globalValues, directValues);
            } catch (Exception e) {
                plugin.getLogger().fine("Fehler beim Speichern beim Quit von " + name + ": " + e.getMessage());
            }
        });
    }

    public void flushOnlinePlayersSync() {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (online.isEmpty()) {
            return;
        }
        try {
            Map<UUID, String> names = new HashMap<>();
            List<LeaderboardType> active = activeTypes();
            for (Player player : online) {
                UUID uuid = player.getUniqueId();
                String name = player.getName();
                names.put(uuid, name);
                long firstPlayed = player.getFirstPlayed();

                Map<LeaderboardType, Double> globalValues = new EnumMap<>(LeaderboardType.class);
                Map<LeaderboardType, Map<TimePeriod, Double>> directValues = new EnumMap<>(LeaderboardType.class);
                for (LeaderboardType type : active) {
                    double val = statisticsService.collectSingleOnlineValue(player, type);
                    if (!Double.isNaN(val)) {
                        globalValues.put(type, val);
                    }
                    for (TimePeriod period : new TimePeriod[]{TimePeriod.MONTH, TimePeriod.WEEK}) {
                        if (statisticsService.hasDirectPeriodPlaceholder(type, period)) {
                            double pv = statisticsService.readOfflinePeriodValue(player, type, period);
                            if (!Double.isNaN(pv)) {
                                directValues.computeIfAbsent(type, k -> new EnumMap<>(TimePeriod.class)).put(period, pv);
                            }
                        }
                    }
                }
                persistSinglePlayerState(uuid, name, firstPlayed, globalValues, directValues);
            }
            periodResetManager.getSnapshotDao().upsertPlayersBatch(names);
        } catch (Exception e) {
            plugin.getLogger().warning("Fehler beim Sichern der Leaderboard-Daten vor dem Herunterfahren: " + e.getMessage());
        }
    }

    private void persistSinglePlayerState(UUID uuid, String name, long firstPlayed,
                                          Map<LeaderboardType, Double> globalValues,
                                          Map<LeaderboardType, Map<TimePeriod, Double>> directValues) {
        SnapshotDao dao = periodResetManager.getSnapshotDao();
        dao.upsertPlayersBatch(Map.of(uuid, name));
        for (Map.Entry<LeaderboardType, Double> entry : globalValues.entrySet()) {
            LeaderboardType type = entry.getKey();
            double raw = entry.getValue();
            dao.upsertCachedValuesBatch(type.key(), TimePeriod.GLOBAL.key(), Map.of(uuid, raw), 0L);
            Map<TimePeriod, Double> ensured = periodResetManager.ensureBaselinesForPlayer(type, uuid, name, raw, firstPlayed);
            updateInMemoryBases(type, uuid, ensured);
            for (TimePeriod period : new TimePeriod[]{TimePeriod.MONTH, TimePeriod.WEEK}) {
                Map<TimePeriod, Double> directForType = directValues.get(type);
                if (directForType != null && directForType.containsKey(period)) {
                    dao.upsertCachedValuesBatch(type.key(), period.key(),
                            Map.of(uuid, directForType.get(period)), periodResetManager.getPeriodStart(period));
                } else if (ensured.containsKey(period)) {
                    double pv = Math.max(0.0, raw - ensured.get(period));
                    dao.upsertCachedValuesBatch(type.key(), period.key(),
                            Map.of(uuid, pv), periodResetManager.getPeriodStart(period));
                }
            }
        }
    }

    private void updateInMemoryBases(LeaderboardType type, UUID uuid, Map<TimePeriod, Double> ensured) {
        if (ensured == null || ensured.isEmpty()) {
            return;
        }
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> currentBases = this.baseValues;
        if (currentBases == null) {
            return;
        }
        Map<TimePeriod, Map<UUID, Double>> perType = currentBases.get(type);
        if (perType == null) {
            return;
        }
        for (Map.Entry<TimePeriod, Double> e : ensured.entrySet()) {
            Map<UUID, Double> map = perType.get(e.getKey());
            if (map != null) {
                map.put(uuid, e.getValue());
            }
        }
    }

    private void triggerRefresh() {
        if (!refreshInProgress.compareAndSet(false, true)) {
            refreshPending.set(true);
            return;
        }

        List<LeaderboardType> active = activeTypes();
        Path statsDir = statisticsService.resolveStatsDirectory();

        Map<LeaderboardType, Map<UUID, Double>> onlineValues = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> onlinePeriodValues = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Boolean>> directFlags = new EnumMap<>(LeaderboardType.class);

        for (LeaderboardType type : active) {
            onlineValues.put(type, statisticsService.collectOnlineValues(type));
            Map<TimePeriod, Map<UUID, Double>> perPeriodOnline = new EnumMap<>(TimePeriod.class);
            Map<TimePeriod, Boolean> perPeriodDirect = new EnumMap<>(TimePeriod.class);
            perPeriodDirect.put(TimePeriod.GLOBAL, false);
            for (TimePeriod period : new TimePeriod[]{TimePeriod.MONTH, TimePeriod.WEEK}) {
                boolean direct = statisticsService.hasDirectPeriodPlaceholder(type, period);
                perPeriodDirect.put(period, direct);
                if (direct) {
                    perPeriodOnline.put(period, statisticsService.collectOnlinePeriodValues(type, period));
                }
            }
            onlinePeriodValues.put(type, perPeriodOnline);
            directFlags.put(type, perPeriodDirect);
        }

        Map<UUID, String> onlineNames = new HashMap<>();
        Map<UUID, Long> onlineFirstPlayed = new HashMap<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            onlineNames.put(p.getUniqueId(), p.getName());
            onlineFirstPlayed.put(p.getUniqueId(), p.getFirstPlayed());
        }

        OfflinePlayer[] bukkitOffline = Bukkit.getOfflinePlayers();

        Bukkit.getScheduler().runTaskAsynchronously(plugin.getPlugin(), () -> {
            try {
                periodResetManager.checkAndPerformScheduledResets();
                computeAll(active, statsDir, onlineValues, onlinePeriodValues, directFlags,
                        onlineNames, onlineFirstPlayed, bukkitOffline);
            } catch (Exception e) {
                plugin.getLogger().warning("Fehler beim Aktualisieren der Leaderboard-Daten: " + e.getMessage());
            } finally {
                refreshInProgress.set(false);
                if (refreshPending.compareAndSet(true, false)) {
                    Bukkit.getScheduler().runTask(plugin.getPlugin(), this::triggerRefresh);
                }
            }
        });
    }

    private List<LeaderboardType> activeTypes() {
        var config = plugin.getConfigManager().get();
        List<LeaderboardType> result = new ArrayList<>();
        for (LeaderboardType type : LeaderboardType.values()) {
            if (!config.getBoolean("leaderboard.types." + type.key(), true)) {
                continue;
            }
            if (type == LeaderboardType.MONEY && plugin.getEconomy() == null
                    && !hasAnyConfiguredPlaceholder(type)) {
                continue;
            }
            result.add(type);
        }
        return result;
    }

    private boolean hasAnyConfiguredPlaceholder(LeaderboardType type) {
        var cfg = plugin.getConfigManager().get();
        String base = "leaderboard.value-placeholders." + type.key() + ".";
        return !cfg.getString(base + "placeholder", "").isBlank()
                || !cfg.getString(base + "week-placeholder", "").isBlank()
                || !cfg.getString(base + "month-placeholder", "").isBlank();
    }

    private void computeAll(List<LeaderboardType> active,
                            Path statsDir,
                            Map<LeaderboardType, Map<UUID, Double>> onlineValues,
                            Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> onlinePeriodValues,
                            Map<LeaderboardType, Map<TimePeriod, Boolean>> directFlags,
                            Map<UUID, String> onlineNames,
                            Map<UUID, Long> onlineFirstPlayed,
                            OfflinePlayer[] bukkitOffline) {

        SnapshotDao dao = periodResetManager.getSnapshotDao();

        Map<UUID, String> dbPlayers = dao.loadAllKnownPlayers();
        Map<UUID, OfflinePlayer> allPlayers = new HashMap<>();
        Map<UUID, String> nameCache = new HashMap<>();

        for (OfflinePlayer offline : bukkitOffline) {
            if (offline == null) continue;
            UUID uuid = offline.getUniqueId();
            allPlayers.put(uuid, offline);
            String n = offline.getName();
            if (n != null && !n.isBlank()) {
                nameCache.put(uuid, n);
            }
        }
        for (Map.Entry<UUID, String> e : dbPlayers.entrySet()) {
            UUID uuid = e.getKey();
            allPlayers.computeIfAbsent(uuid, Bukkit::getOfflinePlayer);
            if (e.getValue() != null && !e.getValue().isBlank()) {
                nameCache.putIfAbsent(uuid, e.getValue());
            }
        }
        for (UUID statsUuid : scanStatsDirectoryUuids(statsDir)) {
            OfflinePlayer op = allPlayers.computeIfAbsent(statsUuid, Bukkit::getOfflinePlayer);
            String n = op.getName();
            if (n != null && !n.isBlank()) {
                nameCache.putIfAbsent(statsUuid, n);
            }
        }
        for (Map.Entry<UUID, String> e : onlineNames.entrySet()) {
            UUID uuid = e.getKey();
            allPlayers.computeIfAbsent(uuid, Bukkit::getOfflinePlayer);
            nameCache.put(uuid, e.getValue());
        }

        Map<UUID, String> namesToSave = new HashMap<>();
        for (Map.Entry<UUID, String> e : nameCache.entrySet()) {
            String prev = dbPlayers.get(e.getKey());
            if (e.getValue() != null && !e.getValue().isBlank() && !e.getValue().equals("???")
                    && !e.getValue().equals(prev)) {
                namesToSave.put(e.getKey(), e.getValue());
            }
        }
        if (!namesToSave.isEmpty()) {
            try {
                dao.upsertPlayersBatch(namesToSave);
            } catch (Exception e) {
                plugin.getLogger().fine("Konnte Spielernamen-Cache nicht speichern: " + e.getMessage());
            }
        }

        Map<String, UUID> nameToUuid = new HashMap<>();
        for (Map.Entry<UUID, String> e : nameCache.entrySet()) {
            if (e.getValue() != null && !e.getValue().isBlank() && !e.getValue().equals("???")) {
                nameToUuid.putIfAbsent(e.getValue().toLowerCase(Locale.ROOT), e.getKey());
            }
        }

        Map<LeaderboardType, Map<TimePeriod, List<LeaderboardEntry>>> newData = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, Integer>>> newRanks = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, LeaderboardEntry>>> newEntryByUuid = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> newBaseValues = new EnumMap<>(LeaderboardType.class);

        int maxRankCfg = plugin.getConfigManager().get().getInt("leaderboard.max-rank", 50);
        int topFallbackLimit = maxRankCfg > 0 ? Math.max(50, maxRankCfg) : 100;

        for (LeaderboardType type : active) {
            periodResetManager.checkSourceChange(type, statisticsService.getSourceFingerprint(type));

            Map<UUID, Double> onlineGlobal = onlineValues.getOrDefault(type, Map.of());
            Map<TimePeriod, Map<UUID, Double>> onlinePeriods = onlinePeriodValues.getOrDefault(type, Map.of());
            Map<TimePeriod, Boolean> directForType = directFlags.getOrDefault(type, Map.of());

            Map<UUID, SnapshotRecord> monthSnapshots = periodResetManager.loadSnapshots(type, TimePeriod.MONTH);
            Map<UUID, SnapshotRecord> weekSnapshots = periodResetManager.loadSnapshots(type, TimePeriod.WEEK);

            Map<UUID, SnapshotDao.CachedValue> cachedGlobal = dao.loadCachedValues(type.key(), TimePeriod.GLOBAL.key());
            Map<UUID, SnapshotDao.CachedValue> cachedMonth = dao.loadCachedValues(type.key(), TimePeriod.MONTH.key());
            Map<UUID, SnapshotDao.CachedValue> cachedWeek = dao.loadCachedValues(type.key(), TimePeriod.WEEK.key());

            Map<UUID, Double> freshGlobalRaw = new HashMap<>();
            Map<UUID, Double> displayGlobalValues = new HashMap<>();
            Map<UUID, Double> validGlobalToCache = new HashMap<>();
            int offlineGlobalNaN = 0;

            for (Map.Entry<UUID, OfflinePlayer> playerEntry : allPlayers.entrySet()) {
                UUID uuid = playerEntry.getKey();
                if (exclusionService.isExcluded(type, uuid)) {
                    continue;
                }
                double raw;
                if (onlineGlobal.containsKey(uuid)) {
                    raw = onlineGlobal.get(uuid);
                } else {
                    raw = statisticsService.readOfflineValue(playerEntry.getValue(), type, statsDir);
                    if (Double.isNaN(raw)) {
                        offlineGlobalNaN++;
                    }
                }
                freshGlobalRaw.put(uuid, raw);
                if (!Double.isNaN(raw)) {
                    displayGlobalValues.put(uuid, raw);
                    validGlobalToCache.put(uuid, raw);
                } else {
                    SnapshotDao.CachedValue cached = cachedGlobal.get(uuid);
                    displayGlobalValues.put(uuid, cached != null ? Math.max(0.0, cached.value()) : 0.0);
                }
            }

            if (offlineGlobalNaN > 0 && statisticsService.isStoneSmpCorePlaytime(type, TimePeriod.GLOBAL)) {
                applyStoneSmpCoreTopFallback(type, TimePeriod.GLOBAL, topFallbackLimit,
                        nameToUuid, nameCache, allPlayers, displayGlobalValues, validGlobalToCache);
            }

            if (!validGlobalToCache.isEmpty()) {
                try {
                    dao.upsertCachedValuesBatch(type.key(), TimePeriod.GLOBAL.key(), validGlobalToCache, 0L);
                } catch (Exception ignored) {}
            }

            Map<TimePeriod, List<LeaderboardEntry>> perPeriod = new EnumMap<>(TimePeriod.class);
            Map<TimePeriod, Map<UUID, Integer>> perPeriodRanks = new EnumMap<>(TimePeriod.class);
            Map<TimePeriod, Map<UUID, LeaderboardEntry>> perPeriodEntryByUuid = new EnumMap<>(TimePeriod.class);
            Map<TimePeriod, Map<UUID, Double>> perPeriodBases = new EnumMap<>(TimePeriod.class);

            for (TimePeriod period : TimePeriod.values()) {
                Map<UUID, Double> periodValues = new HashMap<>();
                Map<UUID, Double> basesForLive = new ConcurrentHashMap<>();

                if (period == TimePeriod.GLOBAL) {
                    periodValues.putAll(displayGlobalValues);
                } else {
                    boolean isDirect = Boolean.TRUE.equals(directForType.get(period));
                    long periodStart = periodResetManager.getPeriodStart(period);
                    Map<UUID, SnapshotDao.CachedValue> cachedPeriod = (period == TimePeriod.MONTH) ? cachedMonth : cachedWeek;
                    Map<UUID, Double> validPeriodToCache = new HashMap<>();

                    if (isDirect) {
                        Map<UUID, Double> onlineForPeriod = onlinePeriods.getOrDefault(period, Map.of());
                        int offlinePeriodNaN = 0;

                        for (Map.Entry<UUID, OfflinePlayer> playerEntry : allPlayers.entrySet()) {
                            UUID uuid = playerEntry.getKey();
                            if (exclusionService.isExcluded(type, uuid)) {
                                continue;
                            }
                            double val;
                            if (onlineForPeriod.containsKey(uuid)) {
                                val = onlineForPeriod.get(uuid);
                            } else {
                                val = statisticsService.readOfflinePeriodValue(playerEntry.getValue(), type, period);
                                if (Double.isNaN(val)) {
                                    offlinePeriodNaN++;
                                }
                            }
                            if (!Double.isNaN(val)) {
                                periodValues.put(uuid, val);
                                validPeriodToCache.put(uuid, val);
                            } else {
                                SnapshotDao.CachedValue cached = cachedPeriod.get(uuid);
                                double fallback = (cached != null && cached.periodStart() >= periodStart)
                                        ? Math.max(0.0, cached.value()) : 0.0;
                                periodValues.put(uuid, fallback);
                            }
                        }

                        if (offlinePeriodNaN > 0 && statisticsService.isStoneSmpCorePlaytime(type, period)) {
                            applyStoneSmpCoreTopFallback(type, period, topFallbackLimit,
                                    nameToUuid, nameCache, allPlayers, periodValues, validPeriodToCache);
                        }
                    } else {
                        Map<UUID, SnapshotRecord> snapshots = (period == TimePeriod.MONTH) ? monthSnapshots : weekSnapshots;
                        List<SnapshotRecord> pendingUpserts = new ArrayList<>();

                        for (Map.Entry<UUID, OfflinePlayer> playerEntry : allPlayers.entrySet()) {
                            UUID uuid = playerEntry.getKey();
                            if (exclusionService.isExcluded(type, uuid)) {
                                continue;
                            }
                            double raw = freshGlobalRaw.getOrDefault(uuid, Double.NaN);
                            String name = nameCache.getOrDefault(uuid, "???");

                            if (!Double.isNaN(raw)) {
                                long firstPlayed = 0L;
                                if (!snapshots.containsKey(uuid)) {
                                    Long onlineFp = onlineFirstPlayed.get(uuid);
                                    if (onlineFp != null) {
                                        firstPlayed = onlineFp;
                                    } else {
                                        try {
                                            firstPlayed = playerEntry.getValue().getFirstPlayed();
                                        } catch (Throwable ignored) {}
                                    }
                                }
                                double pv = periodResetManager.resolvePeriodValue(
                                        type, period, uuid, name, raw, firstPlayed, snapshots, pendingUpserts);
                                periodValues.put(uuid, pv);
                                validPeriodToCache.put(uuid, pv);
                            } else {
                                SnapshotDao.CachedValue cached = cachedPeriod.get(uuid);
                                double fallback = (cached != null && cached.periodStart() >= periodStart)
                                        ? Math.max(0.0, cached.value()) : 0.0;
                                periodValues.put(uuid, fallback);
                            }
                        }

                        if (!pendingUpserts.isEmpty()) {
                            periodResetManager.saveSnapshotsBatch(pendingUpserts);
                        }
                        for (Map.Entry<UUID, SnapshotRecord> snap : snapshots.entrySet()) {
                            basesForLive.put(snap.getKey(), snap.getValue().baseValue());
                        }
                    }

                    if (!validPeriodToCache.isEmpty()) {
                        try {
                            dao.upsertCachedValuesBatch(type.key(), period.key(), validPeriodToCache, periodStart);
                        } catch (Exception ignored) {}
                    }
                }

                List<LeaderboardEntry> entries = new ArrayList<>(periodValues.size());
                for (Map.Entry<UUID, Double> pe : periodValues.entrySet()) {
                    UUID uuid = pe.getKey();
                    String name = nameCache.getOrDefault(uuid, "???");
                    double value = Math.max(0.0, pe.getValue());
                    entries.add(new LeaderboardEntry(uuid, name, value, formatValue(type, value)));
                }
                entries.sort(entryComparator(displayGlobalValues));

                Map<UUID, Integer> rankMap = new HashMap<>(entries.size() * 2);
                Map<UUID, LeaderboardEntry> entryMap = new HashMap<>(entries.size() * 2);
                for (int i = 0; i < entries.size(); i++) {
                    LeaderboardEntry entry = entries.get(i);
                    rankMap.put(entry.uuid(), i + 1);
                    entryMap.put(entry.uuid(), entry);
                }

                perPeriod.put(period, entries);
                perPeriodRanks.put(period, rankMap);
                perPeriodEntryByUuid.put(period, entryMap);
                perPeriodBases.put(period, basesForLive);
            }

            newData.put(type, perPeriod);
            newRanks.put(type, perPeriodRanks);
            newEntryByUuid.put(type, perPeriodEntryByUuid);
            newBaseValues.put(type, perPeriodBases);
        }

        this.data = newData;
        this.ranks = newRanks;
        this.entryByUuid = newEntryByUuid;
        this.baseValues = newBaseValues;
        this.directPeriodActive = directFlags;
        version.incrementAndGet();
    }

    private void applyStoneSmpCoreTopFallback(LeaderboardType type, TimePeriod period, int limit,
                                              Map<String, UUID> nameToUuid,
                                              Map<UUID, String> nameCache,
                                              Map<UUID, OfflinePlayer> allPlayers,
                                              Map<UUID, Double> targetValues,
                                              Map<UUID, Double> validToCache) {
        Map<String, Double> topMap = statisticsService.readStoneSmpCoreTopListFallback(period, limit);
        if (topMap.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Double> topEntry : topMap.entrySet()) {
            String topName = topEntry.getKey();
            double topTicks = topEntry.getValue();
            UUID uuid = nameToUuid.get(topName.toLowerCase(Locale.ROOT));
            if (uuid == null) {
                try {
                    OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(topName);
                    if (cached != null) {
                        uuid = cached.getUniqueId();
                        allPlayers.putIfAbsent(uuid, cached);
                        nameCache.putIfAbsent(uuid, cached.getName() != null ? cached.getName() : topName);
                        nameToUuid.putIfAbsent(topName.toLowerCase(Locale.ROOT), uuid);
                    }
                } catch (Throwable ignored) {}
            }
            if (uuid != null && !exclusionService.isExcluded(type, uuid)) {
                double existing = targetValues.getOrDefault(uuid, 0.0);
                if (topTicks > existing) {
                    targetValues.put(uuid, topTicks);
                    validToCache.put(uuid, topTicks);
                }
            }
        }
    }

    private Set<UUID> scanStatsDirectoryUuids(Path statsDir) {
        Set<UUID> result = new HashSet<>();
        if (statsDir == null || !Files.isDirectory(statsDir)) {
            return result;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(statsDir, "*.json")) {
            for (Path file : stream) {
                String fileName = file.getFileName().toString();
                if (fileName.length() > 5) {
                    String stem = fileName.substring(0, fileName.length() - 5);
                    try {
                        result.add(UUID.fromString(stem));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        } catch (IOException ignored) {}
        return result;
    }

    private Comparator<LeaderboardEntry> entryComparator(Map<UUID, Double> globalTieBreaker) {
        return (a, b) -> {
            int cmp = Double.compare(b.rawValue(), a.rawValue());
            if (cmp != 0) {
                return cmp;
            }
            if (globalTieBreaker != null) {
                double ga = globalTieBreaker.getOrDefault(a.uuid(), 0.0);
                double gb = globalTieBreaker.getOrDefault(b.uuid(), 0.0);
                int gCmp = Double.compare(gb, ga);
                if (gCmp != 0) {
                    return gCmp;
                }
            }
            return a.name().compareToIgnoreCase(b.name());
        };
    }

    private void triggerLiveRefresh() {
        if (periodResetManager.needsScheduledReset()) {
            triggerRefresh();
            return;
        }
        if (refreshInProgress.get() || Bukkit.getOnlinePlayers().isEmpty()) {
            return;
        }
        Map<LeaderboardType, Map<TimePeriod, List<LeaderboardEntry>>> current = this.data;
        if (current.isEmpty()) {
            return;
        }
        if (!liveRefreshInProgress.compareAndSet(false, true)) {
            return;
        }

        List<LeaderboardType> active = activeTypes();
        Map<LeaderboardType, Map<UUID, Double>> onlineValues = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> onlinePeriodValues = new EnumMap<>(LeaderboardType.class);
        for (LeaderboardType type : active) {
            onlineValues.put(type, statisticsService.collectOnlineValues(type));
            Map<TimePeriod, Map<UUID, Double>> perPeriod = new EnumMap<>(TimePeriod.class);
            for (TimePeriod period : new TimePeriod[]{TimePeriod.MONTH, TimePeriod.WEEK}) {
                if (statisticsService.hasDirectPeriodPlaceholder(type, period)) {
                    perPeriod.put(period, statisticsService.collectOnlinePeriodValues(type, period));
                }
            }
            onlinePeriodValues.put(type, perPeriod);
        }

        Map<UUID, String> onlineNames = new HashMap<>();
        Map<UUID, Long> onlineFirstPlayed = new HashMap<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            onlineNames.put(p.getUniqueId(), p.getName());
            onlineFirstPlayed.put(p.getUniqueId(), p.getFirstPlayed());
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin.getPlugin(), () -> {
            try {
                applyLiveValues(onlineValues, onlinePeriodValues, onlineNames, onlineFirstPlayed);
            } catch (Exception e) {
                plugin.getLogger().warning("Fehler bei der Live-Aktualisierung der Leaderboards: " + e.getMessage());
            } finally {
                liveRefreshInProgress.set(false);
            }
        });
    }

    private void applyLiveValues(Map<LeaderboardType, Map<UUID, Double>> onlineValues,
                                 Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> onlinePeriodValues,
                                 Map<UUID, String> onlineNames,
                                 Map<UUID, Long> onlineFirstPlayed) {
        Map<LeaderboardType, Map<TimePeriod, List<LeaderboardEntry>>> oldData = this.data;
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, Double>>> bases = this.baseValues;
        Map<LeaderboardType, Map<TimePeriod, Boolean>> directMap = this.directPeriodActive;

        Map<LeaderboardType, Map<TimePeriod, List<LeaderboardEntry>>> newData = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, Integer>>> newRanks = new EnumMap<>(LeaderboardType.class);
        Map<LeaderboardType, Map<TimePeriod, Map<UUID, LeaderboardEntry>>> newEntryByUuid = new EnumMap<>(LeaderboardType.class);
        boolean anyChange = false;

        for (Map.Entry<LeaderboardType, Map<TimePeriod, List<LeaderboardEntry>>> typeEntry : oldData.entrySet()) {
            LeaderboardType type = typeEntry.getKey();
            Map<UUID, Double> onlineGlobal = onlineValues.getOrDefault(type, Map.of());
            Map<TimePeriod, Map<UUID, Double>> onlinePerPeriod = onlinePeriodValues.getOrDefault(type, Map.of());
            Map<TimePeriod, Boolean> directForType = directMap.getOrDefault(type, Map.of());

            Map<TimePeriod, List<LeaderboardEntry>> perPeriod = new EnumMap<>(TimePeriod.class);
            Map<TimePeriod, Map<UUID, Integer>> perPeriodRanks = new EnumMap<>(TimePeriod.class);
            Map<TimePeriod, Map<UUID, LeaderboardEntry>> perPeriodEntryByUuid = new EnumMap<>(TimePeriod.class);

            Map<UUID, Double> globalValueLookup = new HashMap<>();
            for (LeaderboardEntry ge : typeEntry.getValue().getOrDefault(TimePeriod.GLOBAL, List.of())) {
                globalValueLookup.put(ge.uuid(), onlineGlobal.getOrDefault(ge.uuid(), ge.rawValue()));
            }
            globalValueLookup.putAll(onlineGlobal);

            for (Map.Entry<TimePeriod, List<LeaderboardEntry>> periodEntry : typeEntry.getValue().entrySet()) {
                TimePeriod period = periodEntry.getKey();
                List<LeaderboardEntry> old = periodEntry.getValue();
                boolean isDirect = period != TimePeriod.GLOBAL && Boolean.TRUE.equals(directForType.get(period));
                Map<UUID, Double> onlineDirect = isDirect ? onlinePerPeriod.getOrDefault(period, Map.of()) : Map.of();
                Map<UUID, Double> baseMap = bases.getOrDefault(type, Map.of()).getOrDefault(period, Map.of());
                long periodStart = periodResetManager.getPeriodStart(period);

                List<LeaderboardEntry> updated = new ArrayList<>(old.size());
                Set<UUID> presentUuids = new HashSet<>(old.size() * 2);
                boolean changed = false;

                for (LeaderboardEntry entry : old) {
                    UUID uuid = entry.uuid();
                    if (exclusionService.isExcluded(type, uuid)) {
                        changed = true;
                        continue;
                    }
                    presentUuids.add(uuid);

                    double newValue = computeLiveValueForPlayer(
                            type, period, isDirect, uuid, entry.rawValue(),
                            onlineGlobal, onlineDirect, baseMap, onlineFirstPlayed, periodStart);
                    String currentName = onlineNames.getOrDefault(uuid, entry.name());

                    if (Double.isNaN(newValue) || (newValue == entry.rawValue() && currentName.equals(entry.name()))) {
                        updated.add(entry);
                        continue;
                    }
                    changed = true;
                    updated.add(new LeaderboardEntry(uuid, currentName, newValue, formatValue(type, newValue)));
                }

                Set<UUID> onlineCandidates = new HashSet<>(onlineGlobal.keySet());
                onlineCandidates.addAll(onlineDirect.keySet());
                for (UUID u : onlineCandidates) {
                    if (presentUuids.contains(u) || exclusionService.isExcluded(type, u)) {
                        continue;
                    }
                    String name = onlineNames.getOrDefault(u, "???");
                    double val = computeLiveValueForPlayer(
                            type, period, isDirect, u, 0.0,
                            onlineGlobal, onlineDirect, baseMap, onlineFirstPlayed, periodStart);
                    if (Double.isNaN(val)) {
                        val = 0.0;
                    }
                    changed = true;
                    updated.add(new LeaderboardEntry(u, name, val, formatValue(type, val)));
                }

                if (changed) {
                    anyChange = true;
                    updated.sort(entryComparator(globalValueLookup));
                    Map<UUID, Integer> rankMap = new HashMap<>(updated.size() * 2);
                    Map<UUID, LeaderboardEntry> entryMap = new HashMap<>(updated.size() * 2);
                    for (int i = 0; i < updated.size(); i++) {
                        LeaderboardEntry e = updated.get(i);
                        rankMap.put(e.uuid(), i + 1);
                        entryMap.put(e.uuid(), e);
                    }
                    perPeriod.put(period, updated);
                    perPeriodRanks.put(period, rankMap);
                    perPeriodEntryByUuid.put(period, entryMap);
                } else {
                    perPeriod.put(period, old);
                    perPeriodRanks.put(period, ranks.getOrDefault(type, Map.of()).getOrDefault(period, Map.of()));
                    perPeriodEntryByUuid.put(period, entryByUuid.getOrDefault(type, Map.of()).getOrDefault(period, Map.of()));
                }
            }

            newData.put(type, perPeriod);
            newRanks.put(type, perPeriodRanks);
            newEntryByUuid.put(type, perPeriodEntryByUuid);
        }

        if (!anyChange) {
            return;
        }
        if (this.data != oldData) {
            return;
        }
        this.data = newData;
        this.ranks = newRanks;
        this.entryByUuid = newEntryByUuid;
        version.incrementAndGet();
    }

    private double computeLiveValueForPlayer(LeaderboardType type, TimePeriod period, boolean isDirect,
                                             UUID uuid, double fallbackPreviousValue,
                                             Map<UUID, Double> onlineGlobal,
                                             Map<UUID, Double> onlineDirect,
                                             Map<UUID, Double> baseMap,
                                             Map<UUID, Long> onlineFirstPlayed,
                                             long periodStart) {
        if (period == TimePeriod.GLOBAL) {
            Double raw = onlineGlobal.get(uuid);
            return raw != null ? Math.max(0.0, raw) : Double.NaN;
        }
        if (isDirect) {
            Double directVal = onlineDirect.get(uuid);
            return directVal != null ? Math.max(0.0, directVal) : Double.NaN;
        }
        Double raw = onlineGlobal.get(uuid);
        if (raw == null) {
            return Double.NaN;
        }
        Double base = baseMap.get(uuid);
        if (base != null) {
            double delta = Math.max(0.0, raw - base);
            if (type == LeaderboardType.PLAYTIME) {
                double maxPossible = periodResetManager.maxPossiblePlaytimeTicks(periodStart);
                if (delta > maxPossible) {
                    return fallbackPreviousValue;
                }
            }
            return delta;
        }
        long firstPlayed = onlineFirstPlayed.getOrDefault(uuid, 0L);
        if (periodResetManager.isMonotonic(type) && firstPlayed > 0L && firstPlayed >= periodStart) {
            if (type != LeaderboardType.PLAYTIME || raw <= periodResetManager.maxPossiblePlaytimeTicks(periodStart)) {
                return Math.max(0.0, raw);
            }
        }
        return fallbackPreviousValue;
    }

    private String formatValue(LeaderboardType type, double value) {
        var config = plugin.getConfigManager().get();
        return switch (type) {
            case PLAYTIME -> TimeUtil.formatPlaytime((long) value, config.getString("leaderboard.format.playtime-format", "%hours%h %minutes%m"));
            case KILLS -> (long) value + config.getString("leaderboard.format.kills-suffix", " Kills");
            case DEATHS -> (long) value + config.getString("leaderboard.format.deaths-suffix", " Tode");
            case MONEY -> {
                var economy = plugin.getEconomy();
                if (economy != null) {
                    yield economy.format(value);
                }
                yield FormatUtil.applyMoneyFormat(value, config.getString("leaderboard.format.money-fallback-format", "#,##0.00 $"));
            }
        };
    }

    public List<LeaderboardEntry> getPage(LeaderboardType type, TimePeriod period, int page, int perPage) {
        List<LeaderboardEntry> all = data.getOrDefault(type, Map.of()).getOrDefault(period, List.of());
        int from = Math.max(0, (page - 1) * perPage);
        if (from >= all.size()) {
            return List.of();
        }
        int to = Math.min(all.size(), from + perPage);
        return all.subList(from, to);
    }

    public int getEntryCount(LeaderboardType type, TimePeriod period) {
        return data.getOrDefault(type, Map.of()).getOrDefault(period, List.of()).size();
    }

    public int getRank(LeaderboardType type, TimePeriod period, UUID uuid) {
        return ranks.getOrDefault(type, Map.of()).getOrDefault(period, Map.of()).getOrDefault(uuid, -1);
    }

    public LeaderboardEntry getEntryForRank(LeaderboardType type, TimePeriod period, int rank) {
        List<LeaderboardEntry> all = data.getOrDefault(type, Map.of()).getOrDefault(period, List.of());
        if (rank < 1 || rank > all.size()) {
            return null;
        }
        return all.get(rank - 1);
    }

    public LeaderboardEntry getEntry(LeaderboardType type, TimePeriod period, UUID uuid) {
        return entryByUuid.getOrDefault(type, Map.of()).getOrDefault(period, Map.of()).get(uuid);
    }
}
