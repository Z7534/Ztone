package de.Z7534.ztone.claims.manager;

import de.Z7534.ztone.claims.config.ConfigManager;
import de.Z7534.ztone.claims.database.ClaimRepository;
import de.Z7534.ztone.claims.model.ChunkPos;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.PlayerData;
import de.Z7534.ztone.claims.model.TrustedPlayer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

/**
 * Ueberwacht die Inaktivitaet von Claim-Besitzern und uebertraegt automatisch Claims
 * von Spielern, die laenger als {@code inactivity-cleanup.days} (Standard: 40 Tage)
 * offline sind, an den virtuellen Besitzer {@code HIGHTEAM} (statt sie zu loeschen) –
 * ausser die Spieler sind explizit abgemeldet ({@code inactivityExempt}).
 * HIGHTEAM-Claims gehoeren keinem Spieler mehr und koennen nur noch von OP-Spielern
 * oder Spielern mit {@code *}-Rechten geunclaimt werden.
 * <p>
 * Nutzt stets {@code Math.max(dbLastSeen, offline.getLastSeen(), offline.getLastPlayed())}
 * inkl. Sekunden/Millisekunden-Normalisierung, damit aktive Spieler niemals wegen eines
 * veralteten {@code claims_players.last_seen}-Eintrags uebertragen werden.
 * <p>
 * Bietet zudem eine automatische &amp; manuelle Wiederherstellung aller durch fruehere
 * {@code InactivityCleanup}-Laeufe geloeschten Claims (inkl. aller Trust-Rechte, Manager, Bans &amp;
 * Flags aus {@code plugins/Ztone/backups/claims_*.db}), ohne bereits neu geclaimte Chunks
 * zu ueberschreiben.
 */
public final class ClaimInactivityManager {

    public static final long MILLIS_PER_DAY = 86_400_000L;
    public static final double DEFAULT_THRESHOLD_DAYS = 40.0;
    public static final double MIN_THRESHOLD_DAYS = 0.00001;
    public static final long MIN_THRESHOLD_MILLIS = 1_000L;
    public static final double DEFAULT_CHECK_INTERVAL_MINUTES = 60.0;
    public static final double MIN_CHECK_INTERVAL_MINUTES = 0.05; // 3 Sekunden (60 Ticks)
    private static final long MIN_PLAUSIBLE_EPOCH_MS = 1_577_836_800_000L; // 2020-01-01

    private final JavaPlugin plugin;
    private final ClaimManager claimManager;
    private final ConfigManager config;

    public ClaimInactivityManager(JavaPlugin plugin, ClaimManager claimManager, ConfigManager config) {
        this.plugin = plugin;
        this.claimManager = claimManager;
        this.config = config;
    }

    public record InactiveCandidate(UUID uuid, String name, int claimCount, long offlineMillis) {
        public long offlineDays() {
            return offlineMillis / MILLIS_PER_DAY;
        }
    }

    public static long toThresholdMillis(double thresholdDays) {
        if (!Double.isFinite(thresholdDays) || thresholdDays <= 0.0) {
            return (long) DEFAULT_THRESHOLD_DAYS * MILLIS_PER_DAY;
        }
        double clamped = Math.max(MIN_THRESHOLD_DAYS, thresholdDays);
        return Math.max(MIN_THRESHOLD_MILLIS, Math.round(clamped * MILLIS_PER_DAY));
    }

    public static long toCheckIntervalTicks(double intervalMinutes) {
        if (!Double.isFinite(intervalMinutes) || intervalMinutes <= 0.0) {
            return (long) DEFAULT_CHECK_INTERVAL_MINUTES * 60L * 20L;
        }
        double clamped = Math.max(MIN_CHECK_INTERVAL_MINUTES, intervalMinutes);
        return Math.max(60L, Math.round(clamped * 60.0 * 20.0));
    }

    public static String formatDays(double days) {
        if (!Double.isFinite(days)) {
            return "40";
        }
        return java.math.BigDecimal.valueOf(days).stripTrailingZeros().toPlainString();
    }

    public static String formatOfflineDuration(long millis) {
        long safeMs = Math.max(0L, millis);
        if (safeMs >= MILLIS_PER_DAY) {
            long days = safeMs / MILLIS_PER_DAY;
            return days + (days == 1L ? " Tag" : " Tage");
        }
        if (safeMs >= 3_600_000L) {
            long hours = safeMs / 3_600_000L;
            return hours + " Std.";
        }
        if (safeMs >= 60_000L) {
            long mins = safeMs / 60_000L;
            return mins + " Min.";
        }
        long secs = safeMs / 1_000L;
        return secs + " Sek.";
    }

    public static String formatOfflineDurationDative(long millis) {
        long safeMs = Math.max(0L, millis);
        if (safeMs >= MILLIS_PER_DAY) {
            long days = safeMs / MILLIS_PER_DAY;
            return days + (days == 1L ? " Tag" : " Tagen");
        }
        return formatOfflineDuration(safeMs);
    }

    public record CleanupResult(int affectedPlayers, int transferredClaims) {
    }

    public record RestoreResult(int restoredClaims, int restoredChunks, int restoredTrusts,
                                int skippedOccupiedChunks, int skippedAlreadyOccupiedClaims) {
    }

    public record RightsSyncResult(int updatedClaims, int addedTrusts, int addedManagers, int addedBans,
                                   int missingBackupClaims) {
    }

    /**
     * Ermittelt den echten letzten Online-Zeitpunkt eines Spielers als Maximum aus
     * Claims-Datenbank ({@code last_seen}) und Server-Playerdata ({@code getLastSeen} / {@code getLastPlayed}).
     */
    public long resolveEffectiveLastSeen(PlayerData pd) {
        long now = System.currentTimeMillis();
        if (Bukkit.getPlayer(pd.uuid()) != null) {
            if (now - pd.lastSeen() > 60_000L) {
                pd.setLastSeen(now);
                claimManager.savePlayerAsync(pd);
            }
            return now;
        }

        long stored = normalizeEpochMillis(pd.lastSeen());
        OfflinePlayer offline = Bukkit.getOfflinePlayer(pd.uuid());
        long bukkitLastSeen = normalizeEpochMillis(offline.getLastSeen());
        long bukkitLastPlayed = normalizeEpochMillis(offline.getLastPlayed());

        long best = Math.max(stored, Math.max(bukkitLastSeen, bukkitLastPlayed));
        if (best < MIN_PLAUSIBLE_EPOCH_MS) {
            // Unbekannter oder ungueltiger Altdatensatz: sicher ab jetzt zaehlen, niemals blind loeschen
            pd.setLastSeen(now);
            claimManager.savePlayerAsync(pd);
            return now;
        }
        if (best != pd.lastSeen()) {
            pd.setLastSeen(best);
            claimManager.savePlayerAsync(pd);
        }
        return best;
    }

    private static long normalizeEpochMillis(long raw) {
        if (raw <= 0L) {
            return 0L;
        }
        // Falls aus Altbestand in Sekunden statt Millisekunden gespeichert
        if (raw < 10_000_000_000L) {
            return raw * 1000L;
        }
        return raw;
    }

    public long getOfflineMillis(PlayerData pd) {
        if (Bukkit.getPlayer(pd.uuid()) != null) {
            return 0L;
        }
        long lastSeen = resolveEffectiveLastSeen(pd);
        return Math.max(0L, System.currentTimeMillis() - lastSeen);
    }

    public long getOfflineDays(PlayerData pd) {
        return getOfflineMillis(pd) / MILLIS_PER_DAY;
    }

    public List<InactiveCandidate> findInactiveCandidates(double thresholdDays) {
        long thresholdMillis = toThresholdMillis(thresholdDays);
        long now = System.currentTimeMillis();

        List<InactiveCandidate> candidates = new ArrayList<>();
        for (PlayerData pd : claimManager.getAllPlayerData()) {
            if (ClaimManager.isHighTeamOwner(pd.uuid())) {
                continue;
            }
            if (pd.inactivityExempt()) {
                continue;
            }
            if (Bukkit.getPlayer(pd.uuid()) != null) {
                continue;
            }
            List<Claim> claims = claimManager.claimsOf(pd.uuid());
            if (claims.isEmpty()) {
                continue;
            }
            long lastSeen = resolveEffectiveLastSeen(pd);
            long offlineMs = now - lastSeen;
            if (offlineMs >= thresholdMillis) {
                candidates.add(new InactiveCandidate(
                        pd.uuid(),
                        pd.name(),
                        claims.size(),
                        offlineMs
                ));
            }
        }

        candidates.sort(Comparator.comparingLong(InactiveCandidate::offlineMillis).reversed());
        return candidates;
    }

    public List<PlayerData> getExemptPlayers() {
        List<PlayerData> result = new ArrayList<>();
        for (PlayerData pd : claimManager.getAllPlayerData()) {
            if (ClaimManager.isHighTeamOwner(pd.uuid())) {
                continue;
            }
            if (pd.inactivityExempt()) {
                result.add(pd);
            }
        }
        result.sort(Comparator.comparing(PlayerData::name, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public CleanupResult cleanupInactive(double thresholdDays, UUID actorUuid, String actorName) {
        List<InactiveCandidate> candidates = findInactiveCandidates(thresholdDays);
        int affectedPlayers = 0;
        int transferredClaims = 0;

        for (InactiveCandidate candidate : candidates) {
            List<Claim> claims = new ArrayList<>(claimManager.claimsOf(candidate.uuid()));
            if (claims.isEmpty()) {
                continue;
            }
            int transferredForPlayer = 0;
            String durationText = formatOfflineDurationDative(candidate.offlineMillis());
            for (Claim claim : claims) {
                if (claimManager.transferClaimToHighTeam(claim, durationText, actorUuid, actorName)) {
                    transferredForPlayer++;
                }
            }
            if (transferredForPlayer > 0) {
                affectedPlayers++;
                transferredClaims += transferredForPlayer;
                plugin.getLogger().info("[Claims-Inactivity] " + transferredForPlayer + " Claim(s) von "
                        + candidate.name() + " nach " + durationText
                        + " Offline-Zeit an " + ClaimManager.HIGHTEAM_OWNER_NAME + " übertragen.");
            }
        }
        return new CleanupResult(affectedPlayers, transferredClaims);
    }

    public void runAutoCleanup() {
        if (!config.inactivityCleanupEnabled()) {
            return;
        }
        double days = config.inactivityCleanupDays();
        CleanupResult result = cleanupInactive(days, null, "AutoInactivityCleanup");
        if (result.transferredClaims() > 0) {
            plugin.getLogger().info("[Claims-Inactivity] Auto-Cleanup abgeschlossen: "
                    + result.transferredClaims() + " Claim(s) von " + result.affectedPlayers()
                    + " inaktiven Spieler(n) (>" + formatDays(days) + " Tage offline) an "
                    + ClaimManager.HIGHTEAM_OWNER_NAME + " übertragen.");
        }
    }

    /**
     * Stellt alle durch das Alt-{@code InactivityCleanup} geloeschten Claims automatisch (1x pro Log-ID) wieder her.
     */
    public RestoreResult restoreDeletedByInactivity() {
        return restoreDeletedByInactivity(false);
    }

    /**
     * Stellt durch Inaktivitaets-Cleanup geloeschte Claims (erkennbar in {@code claims_logs})
     * einmalig wieder her – inklusive aller Rechte (Trust, Manager, Bans, Visitor-Flags, Clan-/Ally-Trust, Ban-All)
     * aus den vorhandenen SQLite-Backups unter {@code plugins/Ztone/backups/claims_*.db} (Fallback: {@code claims_logs}).
     * <p>
     * Bereits danach neu geclaimte Chunks werden NIEMALS ueberschrieben; bestehende neue Claims bleiben voll erhalten.
     */
    public RestoreResult restoreDeletedByInactivity(boolean includeVerifiedAuto) {
        ClaimRepository repo = claimManager.getClaimRepository();
        List<ClaimRepository.InactivityDeleteRecord> deletedLogs = repo.findInactivityDeletedLogs(includeVerifiedAuto);
        if (deletedLogs.isEmpty()) {
            return new RestoreResult(0, 0, 0, 0, 0);
        }

        Set<Long> alreadyRestoredLogIds = repo.findAlreadyRestoredLogIds();
        List<File> backupFiles = findSortedClaimsBackupFiles();

        int restoredClaims = 0;
        int restoredChunks = 0;
        int restoredTrusts = 0;
        int skippedOccupiedChunks = 0;
        int skippedAlreadyOccupiedClaims = 0;

        for (ClaimRepository.InactivityDeleteRecord del : deletedLogs) {
            if (alreadyRestoredLogIds.contains(del.logId())) {
                continue;
            }

            // Zuerst versuchen, den kompletten Claim (inkl. aller Rechte) aus dem passenden Backup zu laden
            Claim snapshot = del.oldClaimId() != null
                    ? loadClaimFromBackups(backupFiles, del.oldClaimId(), del.ownerUuid())
                    : null;

            Claim candidate;
            boolean fromBackup = snapshot != null;
            if (snapshot != null) {
                candidate = snapshot;
                // Falls im Backup Chunks fehlen sollten, aus Log ergaenzen
                if (candidate.chunks().isEmpty()) {
                    candidate.chunks().addAll(del.chunks());
                }
            } else {
                candidate = new Claim(0L, del.ownerUuid(), del.claimName(), del.world());
                candidate.chunks().addAll(del.chunks());
            }

            // Alle bereits neu geclaimten Chunks herausfiltern (neue Claims / Ueberschreibungen bleiben 100% erhalten!)
            Set<ChunkPos> freeChunks = new LinkedHashSet<>();
            int occupiedForThisClaim = 0;
            for (ChunkPos pos : candidate.chunks()) {
                if (claimManager.getClaimAt(pos) == null) {
                    freeChunks.add(pos);
                } else {
                    occupiedForThisClaim++;
                }
            }
            skippedOccupiedChunks += occupiedForThisClaim;

            if (freeChunks.isEmpty()) {
                skippedAlreadyOccupiedClaims++;
                repo.insertLog(del.logId(), del.claimName(), del.world(), del.ownerUuid(), "InactivityRestore",
                        "INACTIVITY_RESTORE",
                        "Uebersprungen: alle " + occupiedForThisClaim + " Chunk(s) inzwischen neu geclaimt",
                        Collections.emptyList());
                alreadyRestoredLogIds.add(del.logId());
                continue;
            }

            candidate.chunks().clear();
            candidate.chunks().addAll(freeChunks);

            Claim restored = claimManager.restoreFullClaim(candidate);
            if (restored != null) {
                restoredClaims++;
                restoredChunks += restored.chunks().size();
                restoredTrusts += restored.trusted().size();

                // last_seen des Besitzers direkt mit Math.max synchronisieren
                claimManager.findPlayerData(del.ownerUuid()).ifPresent(this::resolveEffectiveLastSeen);

                String details = "Wiederhergestellt aus " + (fromBackup ? "Backup (inkl. aller Rechte: "
                        + restored.trusted().size() + " Trust, " + restored.managers().size() + " Manager, "
                        + restored.banned().size() + " Bans)" : "Claim-Log")
                        + " -> neue Claim-ID #" + restored.id()
                        + " (" + restored.chunks().size() + " Chunks"
                        + (occupiedForThisClaim > 0 ? ", " + occupiedForThisClaim + " bereits neu geclaimte uebersprungen" : "")
                        + ")";
                repo.insertLog(del.logId(), restored.name(), restored.world(), del.ownerUuid(), "InactivityRestore",
                        "INACTIVITY_RESTORE", details, restored.chunks());
                alreadyRestoredLogIds.add(del.logId());
            }
        }

        if (restoredClaims > 0 || skippedAlreadyOccupiedClaims > 0) {
            plugin.getLogger().info("[Claims-Restore] Automatische Wiederherstellung abgeschlossen: "
                    + restoredClaims + " Claim(s) (" + restoredChunks + " Chunks, " + restoredTrusts
                    + " Trust-Eintraege) wiederhergestellt; " + skippedOccupiedChunks
                    + " inzwischen neu geclaimte Chunk(s) unveraendert gelassen.");
        }

        return new RestoreResult(restoredClaims, restoredChunks, restoredTrusts,
                skippedOccupiedChunks, skippedAlreadyOccupiedClaims);
    }

    /**
     * Synchronisiert nachtraeglich fehlende Trust-/Manager-/Ban-/Flag-Rechte fuer Claims,
     * die zuvor nur aus dem Claim-Log (z. B. wegen JDBC-DriverManager-Isolation oder fehlendem Backup)
     * wiederhergestellt wurden. Markiert nur tatsaechlich aus einem Backup synchronisierte Claims als erledigt.
     */
    public RightsSyncResult syncMissingRightsFromBackups() {
        ClaimRepository repo = claimManager.getClaimRepository();
        List<ClaimRepository.RestoredClaimRef> refs = repo.findLogRestoredClaimsNeedingRightsSync();
        if (refs.isEmpty()) {
            return new RightsSyncResult(0, 0, 0, 0, 0);
        }

        List<File> backupFiles = findSortedClaimsBackupFiles();
        if (backupFiles.isEmpty()) {
            plugin.getLogger().warning("[Claims-Restore] Rechte-Sync uebersprungen: keine claims_*.db Backups in plugins/Ztone/backups/ gefunden.");
            return new RightsSyncResult(0, 0, 0, 0, refs.size());
        }

        int updatedClaims = 0;
        int addedTrusts = 0;
        int addedManagers = 0;
        int addedBans = 0;
        int missingBackup = 0;

        for (ClaimRepository.RestoredClaimRef ref : refs) {
            Claim liveClaim = claimManager.getById(ref.newClaimId());
            if (liveClaim == null) {
                continue;
            }
            Claim snapshot = loadClaimFromBackups(backupFiles, ref.oldClaimId(), ref.ownerUuid());
            if (snapshot == null) {
                missingBackup++;
                continue;
            }
            int[] counts = repo.applyBackupRightsToClaim(liveClaim, snapshot);
            updatedClaims++;
            addedTrusts += counts[0];
            addedManagers += counts[1];
            addedBans += counts[2];

            String details = "Rechte aus Backup nachsynchronisiert (Claim #" + liveClaim.id() + "): "
                    + counts[0] + " Trust, " + counts[1] + " Manager, " + counts[2] + " Bans";
            repo.insertLog(ref.deleteLogId(), liveClaim.name(), liveClaim.world(), ref.ownerUuid(), "InactivityRestore",
                    "INACTIVITY_RIGHTS_SYNC", details, Collections.emptyList());
        }

        if (updatedClaims > 0 || missingBackup > 0) {
            plugin.getLogger().info("[Claims-Restore] Rechte-Sync abgeschlossen: " + updatedClaims
                    + " Claim(s) aus " + backupFiles.size() + " Backup(s) aktualisiert (" + addedTrusts
                    + " Trust, " + addedManagers + " Manager, " + addedBans + " Bans wiederhergestellt"
                    + (missingBackup > 0 ? "; " + missingBackup + " Claim(s) nicht in vorhandenen Backups gefunden" : "")
                    + ").");
        }
        return new RightsSyncResult(updatedClaims, addedTrusts, addedManagers, addedBans, missingBackup);
    }

    private List<File> findSortedClaimsBackupFiles() {
        File backupDir = new File(plugin.getDataFolder(), "backups");
        if (!backupDir.isDirectory()) {
            return Collections.emptyList();
        }
        File[] files = backupDir.listFiles((dir, name) -> {
            String lower = name.toLowerCase(Locale.ROOT);
            return lower.contains("claims") && lower.endsWith(".db")
                    && !lower.endsWith("-wal") && !lower.endsWith("-shm");
        });
        if (files == null || files.length == 0) {
            return Collections.emptyList();
        }
        // Neueste Backups zuerst (enthalten die aktuellsten Rechte kurz vor der Loeschung)
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        return Arrays.asList(files);
    }

    private Claim loadClaimFromBackups(List<File> backupFiles, long oldClaimId, UUID expectedOwner) {
        if (backupFiles.isEmpty()) {
            return null;
        }
        org.sqlite.JDBC sqliteDriver = new org.sqlite.JDBC();
        Properties props = new Properties();
        for (File backup : backupFiles) {
            if (!backup.isFile() || backup.length() == 0L) {
                continue;
            }
            String url = "jdbc:sqlite:" + backup.getAbsolutePath();
            try (Connection conn = sqliteDriver.connect(url, props)) {
                if (conn == null) {
                    continue;
                }
                Claim found = null;
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM claims_claims WHERE id = ?")) {
                    ps.setLong(1, oldClaimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            UUID owner = UUID.fromString(rs.getString("owner_uuid"));
                            if (!owner.equals(expectedOwner)) {
                                continue;
                            }
                            found = new Claim(0L, owner, rs.getString("name"), rs.getString("world"));
                            found.setVisitorPermissionMask(rs.getInt("visitor_perm_mask"));
                            found.setCreatedAt(rs.getLong("created_at"));
                            try { found.setClanTrustEnabled(rs.getInt("clan_trust_enabled") == 1); } catch (Exception ignored) {}
                            try { found.setClanPermissionMask(rs.getInt("clan_perm_mask")); } catch (Exception ignored) {}
                            try { found.setAllyTrustEnabled(rs.getInt("ally_trust_enabled") == 1); } catch (Exception ignored) {}
                            try { found.setAllyPermissionMask(rs.getInt("ally_perm_mask")); } catch (Exception ignored) {}
                            try { found.setBanAll(rs.getInt("ban_all") == 1); } catch (Exception ignored) {}
                        }
                    }
                }
                if (found == null) {
                    continue;
                }

                try (PreparedStatement ps = conn.prepareStatement("SELECT chunk_x, chunk_z FROM claims_chunks WHERE claim_id = ?")) {
                    ps.setLong(1, oldClaimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            found.chunks().add(new ChunkPos(found.world(), rs.getInt("chunk_x"), rs.getInt("chunk_z")));
                        }
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("SELECT player_uuid, perm_mask FROM claims_trust WHERE claim_id = ?")) {
                    ps.setLong(1, oldClaimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            UUID u = UUID.fromString(rs.getString("player_uuid"));
                            found.trusted().put(u, new TrustedPlayer(u, rs.getInt("perm_mask")));
                        }
                    }
                } catch (Exception ignored) {}
                try (PreparedStatement ps = conn.prepareStatement("SELECT player_uuid FROM claims_managers WHERE claim_id = ?")) {
                    ps.setLong(1, oldClaimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            found.managers().add(UUID.fromString(rs.getString("player_uuid")));
                        }
                    }
                } catch (Exception ignored) {}
                try (PreparedStatement ps = conn.prepareStatement("SELECT player_uuid FROM claims_bans WHERE claim_id = ?")) {
                    ps.setLong(1, oldClaimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            found.banned().add(UUID.fromString(rs.getString("player_uuid")));
                        }
                    }
                } catch (Exception ignored) {}

                return found;
            } catch (Exception ex) {
                plugin.getLogger().fine("[Claims-Restore] Backup '" + backup.getName() + "' uebersprungen: " + ex.getMessage());
            }
        }
        return null;
    }
}
