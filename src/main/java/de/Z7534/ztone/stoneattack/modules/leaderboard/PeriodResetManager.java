package de.Z7534.ztone.stoneattack.modules.leaderboard;

import de.Z7534.ztone.stoneattack.Stoneattack;
import de.Z7534.ztone.stoneattack.data.dao.SnapshotDao;
import de.Z7534.ztone.stoneattack.data.model.SnapshotRecord;
import de.Z7534.ztone.stoneattack.util.TimeUtil;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PeriodResetManager {

    private static final double PLAYTIME_TOLERANCE_TICKS = 5.0 * 60.0 * 20.0;

    private final Stoneattack plugin;
    private final SnapshotDao snapshotDao;
    private final Object resetLock = new Object();

    private volatile long cachedWeekStart = -1L;
    private volatile long cachedMonthStart = -1L;

    public PeriodResetManager(Stoneattack plugin, SnapshotDao snapshotDao) {
        this.plugin = plugin;
        this.snapshotDao = snapshotDao;
    }

    public SnapshotDao getSnapshotDao() {
        return snapshotDao;
    }

    private ZoneId zone() {
        String zoneName = plugin.getConfigManager().get().getString("leaderboard.reset-timezone", "Europe/Berlin");
        try {
            return ZoneId.of(zoneName);
        } catch (Exception e) {
            return ZoneId.of("Europe/Berlin");
        }
    }

    public boolean needsScheduledReset() {
        ZoneId z = zone();
        long expectedWeek = TimeUtil.currentWeekStart(z).toEpochMilli();
        long expectedMonth = TimeUtil.currentMonthStart(z).toEpochMilli();
        return (cachedWeekStart > 0 && cachedWeekStart < expectedWeek)
                || (cachedMonthStart > 0 && cachedMonthStart < expectedMonth);
    }

    public boolean checkAndPerformScheduledResets() {
        synchronized (resetLock) {
            ZoneId z = zone();
            boolean weekReset = checkPeriodLocked(TimePeriod.WEEK, TimeUtil.currentWeekStart(z));
            boolean monthReset = checkPeriodLocked(TimePeriod.MONTH, TimeUtil.currentMonthStart(z));
            return weekReset || monthReset;
        }
    }

    private boolean checkPeriodLocked(TimePeriod period, Instant expectedStart) {
        long expectedMillis = expectedStart.toEpochMilli();
        long storedMillis = snapshotDao.getPeriodStart(period.key());

        if (storedMillis < expectedMillis) {
            for (LeaderboardType type : LeaderboardType.values()) {
                snapshotDao.deleteAll(type.key(), period.key());
                snapshotDao.deleteCachedValues(type.key(), period.key());
            }
            snapshotDao.setPeriodStart(period.key(), expectedMillis);
            updateCachedPeriodStart(period, expectedMillis);
            plugin.getLogger().info("[Leaderboard] Zeitraum '" + period.key() + "' wurde zurueckgesetzt "
                    + "(neuer Beginn: " + expectedStart + ").");
            return true;
        }

        updateCachedPeriodStart(period, storedMillis);
        return false;
    }

    public boolean checkSourceChange(LeaderboardType type, String fingerprint) {
        synchronized (resetLock) {
            String metaKey = "source:" + type.key();
            String previous = snapshotDao.getMeta(metaKey);
            if (previous == null) {
                snapshotDao.setMeta(metaKey, fingerprint);
                return false;
            }
            if (!previous.equals(fingerprint)) {
                snapshotDao.deleteAll(type.key(), TimePeriod.WEEK.key());
                snapshotDao.deleteAll(type.key(), TimePeriod.MONTH.key());
                snapshotDao.deleteCachedValues(type.key(), TimePeriod.GLOBAL.key());
                snapshotDao.deleteCachedValues(type.key(), TimePeriod.WEEK.key());
                snapshotDao.deleteCachedValues(type.key(), TimePeriod.MONTH.key());
                snapshotDao.setMeta(metaKey, fingerprint);
                plugin.getLogger().info("[Leaderboard] Wertquelle fuer '" + type.key()
                        + "' hat sich geaendert (" + previous + " -> " + fingerprint
                        + "). Wochen-/Monats-Basiswerte wurden automatisch neu initialisiert.");
                return true;
            }
            return false;
        }
    }

    public void manualReset(TimePeriod period) {
        if (period == TimePeriod.GLOBAL) {
            return;
        }
        synchronized (resetLock) {
            ZoneId z = zone();
            long expectedMillis = (period == TimePeriod.WEEK
                    ? TimeUtil.currentWeekStart(z)
                    : TimeUtil.currentMonthStart(z)).toEpochMilli();
            long nowMillis = Math.max(expectedMillis, Instant.now().toEpochMilli());

            for (LeaderboardType type : LeaderboardType.values()) {
                snapshotDao.deleteAll(type.key(), period.key());
                snapshotDao.deleteCachedValues(type.key(), period.key());
            }
            snapshotDao.setPeriodStart(period.key(), nowMillis);
            updateCachedPeriodStart(period, nowMillis);
            plugin.getLogger().info("[Leaderboard] Zeitraum '" + period.key() + "' wurde manuell zurueckgesetzt.");
        }
    }

    public long getPeriodStart(TimePeriod period) {
        if (period == TimePeriod.GLOBAL) {
            return 0L;
        }
        long cached = period == TimePeriod.WEEK ? cachedWeekStart : cachedMonthStart;
        if (cached > 0L) {
            return cached;
        }
        synchronized (resetLock) {
            long stored = snapshotDao.getPeriodStart(period.key());
            if (stored <= 0L) {
                ZoneId z = zone();
                stored = (period == TimePeriod.WEEK
                        ? TimeUtil.currentWeekStart(z)
                        : TimeUtil.currentMonthStart(z)).toEpochMilli();
                snapshotDao.setPeriodStart(period.key(), stored);
            }
            updateCachedPeriodStart(period, stored);
            return stored;
        }
    }

    private void updateCachedPeriodStart(TimePeriod period, long millis) {
        if (period == TimePeriod.WEEK) {
            cachedWeekStart = millis;
        } else if (period == TimePeriod.MONTH) {
            cachedMonthStart = millis;
        }
    }

    public Map<UUID, SnapshotRecord> loadSnapshots(LeaderboardType type, TimePeriod period) {
        if (period == TimePeriod.GLOBAL) {
            return Map.of();
        }
        synchronized (resetLock) {
            return snapshotDao.loadAll(type.key(), period.key());
        }
    }

    public void saveSnapshotsBatch(Collection<SnapshotRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        synchronized (resetLock) {
            snapshotDao.upsertBatch(records);
        }
    }

    public double resolvePeriodValue(LeaderboardType type, TimePeriod period, UUID uuid, String name,
                                     double rawValue, long firstPlayedMillis,
                                     Map<UUID, SnapshotRecord> snapshotsForPeriod,
                                     List<SnapshotRecord> pendingUpserts) {
        if (period == TimePeriod.GLOBAL) {
            return rawValue;
        }
        if (Double.isNaN(rawValue) || Double.isInfinite(rawValue)) {
            return Double.NaN;
        }

        long periodStart = getPeriodStart(period);
        String safeName = (name != null && !name.isBlank()) ? name : "???";
        SnapshotRecord existing = snapshotsForPeriod.get(uuid);

        if (existing == null) {
            double base = rawValue;
            if (isMonotonic(type) && firstPlayedMillis > 0L && firstPlayedMillis >= periodStart) {
                if (type != LeaderboardType.PLAYTIME || rawValue <= maxPossiblePlaytimeTicks(periodStart)) {
                    base = 0.0;
                }
            }
            SnapshotRecord created = new SnapshotRecord(uuid, safeName, type.key(), period.key(), base, periodStart);
            snapshotsForPeriod.put(uuid, created);
            pendingUpserts.add(created);
            return Math.max(0.0, rawValue - base);
        }

        double base = existing.baseValue();
        double delta = rawValue - base;

        if (type == LeaderboardType.PLAYTIME) {
            long effectiveStart = existing.periodStart() > 0L ? existing.periodStart() : periodStart;
            double maxPossible = maxPossiblePlaytimeTicks(effectiveStart);
            if (delta > maxPossible) {
                plugin.getLogger().warning("[Leaderboard] Unmoegliche Spielzeit im Zeitraum '" + period.key()
                        + "' fuer " + safeName + " erkannt (" + Math.round(delta / 20.0 / 3600.0)
                        + "h > maximal moegliche " + Math.round(maxPossible / 20.0 / 3600.0)
                        + "h seit Periodenbeginn) - Basiswert wird automatisch korrigiert.");
                SnapshotRecord repaired = new SnapshotRecord(uuid, safeName, type.key(), period.key(), rawValue, periodStart);
                snapshotsForPeriod.put(uuid, repaired);
                pendingUpserts.add(repaired);
                return 0.0;
            }
        }

        if (isMonotonic(type) && rawValue < base) {
            SnapshotRecord rebased = new SnapshotRecord(uuid, safeName, type.key(), period.key(), rawValue, periodStart);
            snapshotsForPeriod.put(uuid, rebased);
            pendingUpserts.add(rebased);
            return 0.0;
        }

        if (!safeName.equals("???") && !safeName.equals(existing.lastName())) {
            SnapshotRecord renamed = new SnapshotRecord(uuid, safeName, type.key(), period.key(), base, existing.periodStart());
            snapshotsForPeriod.put(uuid, renamed);
            pendingUpserts.add(renamed);
        }

        return Math.max(0.0, delta);
    }

    public Map<TimePeriod, Double> ensureBaselinesForPlayer(LeaderboardType type, UUID uuid, String name,
                                                            double rawValue, long firstPlayedMillis) {
        if (Double.isNaN(rawValue) || Double.isInfinite(rawValue)) {
            return Map.of();
        }
        synchronized (resetLock) {
            checkAndPerformScheduledResets();
            List<SnapshotRecord> toSave = new ArrayList<>(2);
            java.util.EnumMap<TimePeriod, Double> bases = new java.util.EnumMap<>(TimePeriod.class);
            for (TimePeriod period : new TimePeriod[]{TimePeriod.MONTH, TimePeriod.WEEK}) {
                Map<UUID, SnapshotRecord> snapshots = new java.util.HashMap<>(2);
                SnapshotRecord existing = snapshotDao.loadOne(uuid, type.key(), period.key());
                if (existing != null) {
                    snapshots.put(uuid, existing);
                }
                resolvePeriodValue(type, period, uuid, name, rawValue, firstPlayedMillis, snapshots, toSave);
                SnapshotRecord rec = snapshots.get(uuid);
                if (rec != null) {
                    bases.put(period, rec.baseValue());
                }
            }
            if (!toSave.isEmpty()) {
                snapshotDao.upsertBatch(toSave);
            }
            return bases;
        }
    }

    public boolean isMonotonic(LeaderboardType type) {
        return type == LeaderboardType.PLAYTIME
                || type == LeaderboardType.KILLS
                || type == LeaderboardType.DEATHS;
    }

    public double maxPossiblePlaytimeTicks(long periodStartMillis) {
        long elapsedMillis = Math.max(0L, System.currentTimeMillis() - periodStartMillis);
        return (elapsedMillis / 50.0) + PLAYTIME_TOLERANCE_TICKS;
    }
}
