package de.Z7534.ztone.claims.manager;

import de.Z7534.ztone.claims.config.ConfigManager;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Ueberwacht die Inaktivitaet von Claim-Besitzern und entfernt automatisch Claims
 * von Spielern, die laenger als {@code inactivity-cleanup.days} (Standard: 40 Tage)
 * offline sind – ausser sie sind explizit abgemeldet ({@code inactivityExempt}).
 * Sobald sich ein Spieler einloggt, wird sein {@code lastSeen}-Timer zurueckgesetzt.
 */
public final class ClaimInactivityManager {

    public static final long MILLIS_PER_DAY = 86_400_000L;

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

    /**
     * Ermittelt den effektiven letzten Online-Zeitpunkt eines Spielers.
     * Online-Spieler gelten immer als jetzt aktiv.
     * Falls {@code lastSeen} in der DB noch 0 ist, wird auf Bukkit {@code OfflinePlayer#getLastSeen()}
     * zurueckgegriffen oder (falls ebenfalls unbekannt) sicher auf jetzt initialisiert.
     */
    public long resolveEffectiveLastSeen(PlayerData pd) {
        long now = System.currentTimeMillis();
        if (Bukkit.getPlayer(pd.uuid()) != null) {
            return now;
        }
        long stored = pd.lastSeen();
        if (stored > 0L) {
            return stored;
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(pd.uuid());
        long bukkitLastSeen = offline.getLastSeen();
        if (bukkitLastSeen > 0L) {
            pd.setLastSeen(bukkitLastSeen);
            claimManager.savePlayerAsync(pd);
            return bukkitLastSeen;
        }
        // Unbekannter Altdatensatz: sicher ab jetzt zaehlen, niemals blind loeschen
        pd.setLastSeen(now);
        claimManager.savePlayerAsync(pd);
        return now;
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
        CleanupResult result = cleanupInactive(days, null, "InactivityCleanup");
        if (result.deletedClaims() > 0) {
            plugin.getLogger().info("[Claims-Inactivity] Auto-Cleanup abgeschlossen: "
                    + result.deletedClaims() + " Claim(s) von " + result.affectedPlayers()
                    + " inaktiven Spieler(n) (>" + days + " Tage offline) entfernt.");
        }
    }
}
