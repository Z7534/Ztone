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
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

/**
 * Ueberwacht die Inaktivitaet von Claim-Besitzern und entfernt automatisch Claims
 * von Spielern, die laenger als {@code inactivity-cleanup.days} (Standard: 40 Tage)
 * offline sind – ausser sie sind explizit abgemeldet ({@code inactivityExempt}).
 * <p>
 * Nutzt stets {@code Math.max(dbLastSeen, offline.getLastSeen(), offline.getLastPlayed())}
 * inkl. Sekunden/Millisekunden-Normalisierung, damit aktive Spieler niemals wegen eines
 * veralteten {@code claims_players.last_seen}-Eintrags geloescht werden.
 * <p>
 * Bietet zudem eine automatische &amp; manuelle Wiederherstellung aller durch
 * {@code InactivityCleanup} geloeschten Claims (inkl. aller Trust-Rechte, Manager, Bans &amp;
 * Flags aus {@code plugins/Ztone/backups/claims_*.db}), ohne bereits neu geclaimte Chunks
 * zu ueberschreiben.
 */
public final class ClaimInactivityManager {

    public static final long MILLIS_PER_DAY = 86_400_000L;
    private static final long MIN_PLAUSIBLE_EPOCH_MS = 1_577_836_800_000L; // 2020-01-01

    private final JavaPlugin plugin;
    private final ClaimManager claimManager;
    private final ConfigManager config;

    public ClaimInactivityManager(JavaPlugin plugin, ClaimManager claimManager, ConfigManager config) {
        this.plugin = plugin;
        this.claimManager = claimManager;
        this.config = config;
    }

    public record InactiveCandidate(UUID uuid, String name, int claimCount, long offlineDays) {
    }

    public record CleanupResult(int affectedPlayers, int deletedClaims) {
    }

    public record RestoreResult(int restoredClaims, int restoredChunks, int restoredTrusts,
                                int skippedOccupiedChunks, int skippedAlreadyOccupiedClaims) {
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

    public long getOfflineDays(PlayerData pd) {
        if (Bukkit.getPlayer(pd.uuid()) != null) {
            return 0L;
        }
        long lastSeen = resolveEffectiveLastSeen(pd);
        long diff = Math.max(0L, System.currentTimeMillis() - lastSeen);
        return diff / MILLIS_PER_DAY;
    }

    public List<InactiveCandidate> findInactiveCandidates(int thresholdDays) {
        int safeDays = Math.max(1, thresholdDays);
        long thresholdMillis = safeDays * MILLIS_PER_DAY;
        long now = System.currentTimeMillis();

        List<InactiveCandidate> candidates = new ArrayList<>();
        for (PlayerData pd : claimManager.getAllPlayerData()) {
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
                        offlineMs / MILLIS_PER_DAY
                ));
            }
        }

        candidates.sort(Comparator.comparingLong(InactiveCandidate::offlineDays).reversed());
        return candidates;
    }

    public List<PlayerData> getExemptPlayers() {
        List<PlayerData> result = new ArrayList<>();
        for (PlayerData pd : claimManager.getAllPlayerData()) {
            if (pd.inactivityExempt()) {
                result.add(pd);
            }
        }
        result.sort(Comparator.comparing(PlayerData::name, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public CleanupResult cleanupInactive(int thresholdDays, UUID actorUuid, String actorName) {
        List<InactiveCandidate> candidates = findInactiveCandidates(thresholdDays);
        int affectedPlayers = 0;
        int deletedClaims = 0;

        for (InactiveCandidate candidate : candidates) {
            List<Claim> claims = new ArrayList<>(claimManager.claimsOf(candidate.uuid()));
            if (claims.isEmpty()) {
                continue;
            }
            int removedForPlayer = 0;
            for (Claim claim : claims) {
                claimManager.deleteClaim(claim, actorUuid, actorName);
                removedForPlayer++;
            }
            if (removedForPlayer > 0) {
                affectedPlayers++;
                deletedClaims += removedForPlayer;
                plugin.getLogger().info("[Claims-Inactivity] " + removedForPlayer + " Claim(s) von "
                        + candidate.name() + " nach " + candidate.offlineDays() + " Tagen Offline-Zeit entfernt.");
            }
        }
        return new CleanupResult(affectedPlayers, deletedClaims);
    }

    public void runAutoCleanup() {
        if (!config.inactivityCleanupEnabled()) {
            return;
        }
        int days = config.inactivityCleanupDays();
        CleanupResult result = cleanupInactive(days, null, "AutoInactivityCleanup");
        if (result.deletedClaims() > 0) {
            plugin.getLogger().info("[Claims-Inactivity] Auto-Cleanup abgeschlossen: "
                    + result.deletedClaims() + " Claim(s) von " + result.affectedPlayers()
                    + " inaktiven Spieler(n) (>" + days + " Tage offline) entfernt.");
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

    private List<File> findSortedClaimsBackupFiles() {
        File backupDir = new File(plugin.getDataFolder(), "backups");
        if (!backupDir.isDirectory()) {
            return Collections.emptyList();
        }
        File[] files = backupDir.listFiles((dir, name) ->
                name.startsWith("claims_") && name.endsWith(".db") && !name.endsWith("-wal") && !name.endsWith("-shm"));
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
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ignored) {
        }
        for (File backup : backupFiles) {
            if (!backup.isFile() || backup.length() == 0L) {
                continue;
            }
            String url = "jdbc:sqlite:" + backup.getAbsolutePath();
            try (Connection conn = DriverManager.getConnection(url)) {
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
                            try { found.setAllyTrustEnabled(rs.getInt("ally_trust_enabled") == 1); } catch (Exception ignored) {}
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
            } catch (Exception ignored) {
                // Naechstes Backup pruefen
            }
        }
        return null;
    }
}
