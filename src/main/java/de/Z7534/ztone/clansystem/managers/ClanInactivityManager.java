package de.Z7534.ztone.clansystem.managers;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanMember;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.*;

/**
 * Ueberwacht die Inaktivitaet ganzer Clans: Erst wenn WIRKLICH ALLE Mitglieder eines Clans
 * laenger als {@code inactivity-cleanup.days} (Standard: 40 Tage) nicht online waren,
 * wird der Clan automatisch aufgeloest – ausser der Clan ist per Admin-Befehl
 * ({@code /clanadmin inactivity exempt <clan>}) abgemeldet/geschuetzt.
 * Befindet sich Guthaben in der Clankasse ({@code balance > 0}), wird der gesamte Betrag
 * vor der Aufloesung per Vault-Economy auf das Konto des zuletzt online gewesenen
 * Clan-Mitglieds ausgezahlt.
 * Sobald sich auch nur ein einziges Mitglied einloggt, wird dessen Timer sofort zurueckgesetzt.
 */
public class ClanInactivityManager {

    public static final long MILLIS_PER_DAY = 86_400_000L;
    private static final long MIN_PLAUSIBLE_EPOCH_MS = 1_577_836_800_000L; // 2020-01-01

    private final Ztone plugin;
    private BukkitTask task;

    public record LastActiveMember(UUID uuid, long lastSeen) {
    }

    public record ClanActivityStatus(boolean anyOnline, long mostRecentLastSeen,
                                     long offlineDays, UUID mostRecentMemberUuid,
                                     String mostRecentMemberName) {
    }

    public record InactiveClanCandidate(Clan clan, long offlineDays,
                                        UUID lastActiveMemberUuid, String lastActiveMemberName,
                                        int memberCount) {
    }

    public record CleanupResult(int deletedClans, int paidOutClans, double totalPaidOut, int skippedPayoutErrors) {
    }

    public record ClanRestoreResult(int restoredClans, int restoredMembers, int skippedExistingClans, int scannedBackups) {
    }

    public ClanInactivityManager(Ztone plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        if (!plugin.getConfigManager().isClansystemEnabled()
                || !plugin.getConfigManager().isClanInactivityCleanupEnabled()) {
            return;
        }
        long intervalTicks = plugin.getConfigManager().getClanInactivityCheckIntervalMinutes() * 60L * 20L;
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::runAutoCleanup, intervalTicks, intervalTicks);
    }

    public void stop() {
        if (task != null && !task.isCancelled()) {
            task.cancel();
            task = null;
        }
    }

    public void touchMemberActivity(Player player) {
        if (player == null || plugin.getClanManager() == null) {
            return;
        }
        Clan clan = plugin.getClanManager().getClanByPlayer(player);
        if (clan == null) {
            return;
        }
        ClanMember member = clan.getMember(player.getUniqueId());
        if (member == null) {
            return;
        }
        long now = System.currentTimeMillis();
        member.setLastSeen(now);
        plugin.getDatabaseManager().updateMemberLastSeen(player.getUniqueId(), now);
    }

    public void touchAllOnlineMembers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            touchMemberActivity(player);
        }
    }

    public void resetClanActivity(Clan clan) {
        if (clan == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (ClanMember member : clan.getMembers().values()) {
            member.setLastSeen(now);
            plugin.getDatabaseManager().updateMemberLastSeen(member.getUuid(), now);
        }
    }

    public long resolveEffectiveMemberLastSeen(ClanMember member) {
        long now = System.currentTimeMillis();
        if (member.isOnline()) {
            if (now - member.getLastSeen() > 60_000L) {
                member.setLastSeen(now);
                plugin.getDatabaseManager().updateMemberLastSeen(member.getUuid(), now);
            }
            return now;
        }
        long stored = normalizeEpochMillis(member.getLastSeen());
        OfflinePlayer offline = Bukkit.getOfflinePlayer(member.getUuid());
        long bukkitLastSeen = normalizeEpochMillis(offline.getLastSeen());
        long bukkitLastPlayed = normalizeEpochMillis(offline.getLastPlayed());

        long best = Math.max(stored, Math.max(bukkitLastSeen, bukkitLastPlayed));
        if (best < MIN_PLAUSIBLE_EPOCH_MS) {
            // Unbekannter oder ungueltiger Altdatensatz: sicher ab jetzt zaehlen, niemals blind loeschen
            member.setLastSeen(now);
            plugin.getDatabaseManager().updateMemberLastSeen(member.getUuid(), now);
            return now;
        }
        if (best != member.getLastSeen()) {
            member.setLastSeen(best);
            plugin.getDatabaseManager().updateMemberLastSeen(member.getUuid(), best);
        }
        return best;
    }

    private static long normalizeEpochMillis(long raw) {
        if (raw <= 0L) {
            return 0L;
        }
        if (raw < 10_000_000_000L) {
            return raw * 1000L;
        }
        return raw;
    }

    /**
     * Ermittelt anhand der effektiven {@code lastSeen}-Zeitstempel das Mitglied, das zuletzt online war.
     * Bei identischem Zeitstempel wird der Clan-Leader bevorzugt; bei leerer Mitgliederliste gilt
     * {@code fallbackLeaderUuid} als Fallback.
     */
    public static LastActiveMember selectMostRecentMember(Map<UUID, Long> memberLastSeen, UUID fallbackLeaderUuid) {
        UUID bestUuid = null;
        long bestSeen = Long.MIN_VALUE;
        if (memberLastSeen != null) {
            for (Map.Entry<UUID, Long> entry : memberLastSeen.entrySet()) {
                UUID uuid = entry.getKey();
                if (uuid == null) {
                    continue;
                }
                long seen = entry.getValue() != null ? entry.getValue() : 0L;
                if (bestUuid == null || seen > bestSeen
                        || (seen == bestSeen && uuid.equals(fallbackLeaderUuid))) {
                    bestUuid = uuid;
                    bestSeen = seen;
                }
            }
        }
        if (bestUuid == null && fallbackLeaderUuid != null) {
            return new LastActiveMember(fallbackLeaderUuid, 0L);
        }
        return bestUuid != null ? new LastActiveMember(bestUuid, Math.max(0L, bestSeen)) : null;
    }

    /**
     * Berechnet den auszahlbaren Betrag aus einer Clankasse (auf 2 Nachkommastellen gerundet).
     * Negative Werte (Schulden) oder ungueltige Werte ergeben {@code 0.0}.
     */
    public static double computePayoutAmount(double rawBalance) {
        if (!Double.isFinite(rawBalance) || rawBalance <= 0.0) {
            return 0.0;
        }
        double rounded = Math.round(rawBalance * 100.0) / 100.0;
        return rounded > 0.0 ? rounded : 0.0;
    }

    private static String resolveMemberDisplayName(Clan clan, UUID uuid) {
        if (uuid == null) {
            return "-";
        }
        if (clan != null) {
            ClanMember m = clan.getMember(uuid);
            if (m != null && m.getName() != null && !m.getName().isBlank()) {
                return m.getName();
            }
        }
        OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
        return op.getName() != null ? op.getName() : uuid.toString();
    }

    /**
     * Ermittelt den juengsten Aktivitaetszeitpunkt ueber ALLE Mitglieder des Clans.
     * Nur wenn wirklich ALLE Mitglieder laenger als X Tage offline sind, gilt der Clan als inaktiv.
     */
    public ClanActivityStatus evaluateClanActivity(Clan clan) {
        long now = System.currentTimeMillis();
        if (clan.getMembers().isEmpty()) {
            long ref = clan.getCreatedAt() > 0L ? clan.getCreatedAt() : now;
            long diffDays = Math.max(0L, now - ref) / MILLIS_PER_DAY;
            UUID fallbackUuid = clan.getLeaderUuid();
            return new ClanActivityStatus(false, ref, diffDays, fallbackUuid, resolveMemberDisplayName(clan, fallbackUuid));
        }

        Map<UUID, Long> effectiveSeen = new LinkedHashMap<>();
        for (ClanMember member : clan.getMembers().values()) {
            if (member.isOnline()) {
                return new ClanActivityStatus(true, now, 0L, member.getUuid(), member.getName());
            }
            effectiveSeen.put(member.getUuid(), resolveEffectiveMemberLastSeen(member));
        }

        LastActiveMember latest = selectMostRecentMember(effectiveSeen, clan.getLeaderUuid());
        UUID latestUuid = latest != null ? latest.uuid() : clan.getLeaderUuid();
        long maxLastSeen = latest != null ? latest.lastSeen() : 0L;
        String latestMemberName = resolveMemberDisplayName(clan, latestUuid);
        long diffDays = Math.max(0L, now - maxLastSeen) / MILLIS_PER_DAY;
        return new ClanActivityStatus(false, maxLastSeen, diffDays, latestUuid, latestMemberName);
    }

    public List<InactiveClanCandidate> findInactiveClans(int thresholdDays) {
        int safeDays = Math.max(1, thresholdDays);
        long thresholdMillis = safeDays * MILLIS_PER_DAY;
        long now = System.currentTimeMillis();

        List<InactiveClanCandidate> candidates = new ArrayList<>();
        for (Clan clan : plugin.getClanManager().getAllClans()) {
            if (clan.isInactivityExempt()) {
                continue;
            }
            ClanActivityStatus status = evaluateClanActivity(clan);
            if (status.anyOnline()) {
                continue;
            }
            if ((now - status.mostRecentLastSeen()) >= thresholdMillis) {
                candidates.add(new InactiveClanCandidate(
                        clan,
                        status.offlineDays(),
                        status.mostRecentMemberUuid(),
                        status.mostRecentMemberName(),
                        clan.getMemberCount()
                ));
            }
        }
        candidates.sort(Comparator.comparingLong(InactiveClanCandidate::offlineDays).reversed());
        return candidates;
    }

    public List<Clan> getExemptClans() {
        List<Clan> result = new ArrayList<>();
        for (Clan clan : plugin.getClanManager().getAllClans()) {
            if (clan.isInactivityExempt()) {
                result.add(clan);
            }
        }
        result.sort(Comparator.comparing(Clan::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public CleanupResult cleanupInactiveClans(int thresholdDays, String initiatorName) {
        List<InactiveClanCandidate> candidates = findInactiveClans(thresholdDays);
        int deleted = 0;
        int paidOutClans = 0;
        double totalPaidOut = 0.0;
        int skippedPayoutErrors = 0;
        EconomyManager eco = plugin.getEconomyManager();

        for (InactiveClanCandidate candidate : candidates) {
            Clan clan = candidate.clan();
            if (plugin.getClanManager().getClan(clan.getId()) == null) {
                continue;
            }
            if (clan.getMembers().values().stream().anyMatch(ClanMember::isOnline)) {
                continue;
            }

            String clanName = clan.getName();
            UUID recipientUuid = candidate.lastActiveMemberUuid() != null
                    ? candidate.lastActiveMemberUuid()
                    : clan.getLeaderUuid();
            String recipientName = (candidate.lastActiveMemberName() != null && !"-".equals(candidate.lastActiveMemberName()))
                    ? candidate.lastActiveMemberName()
                    : resolveMemberDisplayName(clan, recipientUuid);

            double rawBalance;
            double payoutAmount;
            synchronized (clan) {
                rawBalance = clan.getBalance();
                payoutAmount = computePayoutAmount(rawBalance);
                if (payoutAmount > 0.0) {
                    clan.setBalance(0.0);
                }
            }

            if (payoutAmount > 0.0) {
                String formattedPayout = eco != null
                        ? eco.format(payoutAmount)
                        : String.format(Locale.GERMANY, "%,.2f $", payoutAmount);

                if (recipientUuid == null) {
                    synchronized (clan) {
                        clan.setBalance(rawBalance);
                    }
                    skippedPayoutErrors++;
                    plugin.getLogger().warning("[Clan-Inactivity] Clan '" + clanName + "' hat " + formattedPayout
                            + " in der Clankasse, aber kein Zielspieler konnte ermittelt werden – Löschung übersprungen.");
                    continue;
                }

                if (eco == null || !eco.hasEconomy()) {
                    synchronized (clan) {
                        clan.setBalance(rawBalance);
                    }
                    skippedPayoutErrors++;
                    plugin.getLogger().warning("[Clan-Inactivity] Clan '" + clanName + "' hat " + formattedPayout
                            + " in der Clankasse, aber keine Vault-Economy ist verfügbar – Löschung übersprungen, damit kein Guthaben verloren geht.");
                    continue;
                }

                OfflinePlayer recipient = Bukkit.getOfflinePlayer(recipientUuid);
                if (!eco.depositPlayer(recipient, payoutAmount)) {
                    synchronized (clan) {
                        clan.setBalance(rawBalance);
                    }
                    skippedPayoutErrors++;
                    plugin.getLogger().warning("[Clan-Inactivity] Auszahlung der Clankasse (" + formattedPayout
                            + ") von Clan '" + clanName + "' an " + recipientName + " (" + recipientUuid
                            + ") fehlgeschlagen – Löschung übersprungen.");
                    continue;
                }

                paidOutClans++;
                totalPaidOut = Math.round((totalPaidOut + payoutAmount) * 100.0) / 100.0;
                plugin.getLogger().info("[Clan-Inactivity] Clankasse (" + formattedPayout + ") von Clan '" + clanName
                        + "' wurde an den zuletzt aktiven Spieler " + recipientName + " (" + recipientUuid + ") ausgezahlt.");
            }

            plugin.getClanManager().disbandClan(clan);
            deleted++;
            String payoutNote = payoutAmount > 0.0
                    ? (", Clankasse " + (eco != null ? eco.format(payoutAmount) : String.format(Locale.GERMANY, "%,.2f $", payoutAmount))
                            + " -> " + recipientName)
                    : "";
            plugin.getLogger().info("[Clan-Inactivity] Clan '" + clanName + "' (" + candidate.memberCount()
                    + " Mitglieder, zuletzt aktiv: " + recipientName
                    + " vor " + candidate.offlineDays() + " Tagen" + payoutNote + ") wurde von " + initiatorName + " entfernt.");
        }
        return new CleanupResult(deleted, paidOutClans, totalPaidOut, skippedPayoutErrors);
    }

    public void runAutoCleanup() {
        if (!plugin.getConfigManager().isClanInactivityCleanupEnabled()) {
            return;
        }
        int days = plugin.getConfigManager().getClanInactivityCleanupDays();
        CleanupResult result = cleanupInactiveClans(days, "InactivityCleanup");
        if (result.deletedClans() > 0) {
            EconomyManager eco = plugin.getEconomyManager();
            String payoutSummary = result.totalPaidOut() > 0.0
                    ? " (ausgezahlte Clankassen: " + (eco != null ? eco.format(result.totalPaidOut()) : String.format(Locale.GERMANY, "%,.2f $", result.totalPaidOut()))
                            + " aus " + result.paidOutClans() + " Clan(s))"
                    : "";
            plugin.getLogger().info("[Clan-Inactivity] Auto-Cleanup abgeschlossen: "
                    + result.deletedClans() + " inaktive(r) Clan(s) (alle Mitglieder >" + days + " Tage offline) entfernt" + payoutSummary + ".");
        }
    }

    /**
     * Stellt fehlende Clans aus den SQLite-Backups unter {@code plugins/Ztone/backups/*clans*.db} wieder her
     * (inkl. Ränge, Mitglieder, Homes, Warps & Clan-Truhe), ohne bereits bestehende Clans oder Spieler,
     * die inzwischen in einem anderen Clan sind, zu überschreiben.
     */
    public ClanRestoreResult restoreMissingClansFromBackups() {
        File backupDir = new File(plugin.getDataFolder(), "backups");
        if (!backupDir.isDirectory()) {
            return new ClanRestoreResult(0, 0, 0, 0);
        }
        File[] files = backupDir.listFiles((dir, name) -> {
            String lower = name.toLowerCase(Locale.ROOT);
            return lower.contains("clans") && lower.endsWith(".db")
                    && !lower.endsWith("-wal") && !lower.endsWith("-shm");
        });
        if (files == null || files.length == 0) {
            return new ClanRestoreResult(0, 0, 0, 0);
        }
        // Neueste Backups zuerst (aktuellster Stand fehlender Clans)
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());

        String livePrefix = plugin.getDatabaseManager().getTablePrefix();
        if (livePrefix == null || livePrefix.isBlank()) {
            livePrefix = "clan_";
        }
        org.sqlite.JDBC sqliteDriver = new org.sqlite.JDBC();
        Properties props = new Properties();

        int restoredClans = 0;
        int restoredMembers = 0;
        int skippedExisting = 0;
        Set<String> restoredClanNames = new HashSet<>();
        Set<UUID> restoredPlayerUuids = new HashSet<>();

        for (File backup : files) {
            if (!backup.isFile() || backup.length() == 0L) {
                continue;
            }
            String url = "jdbc:sqlite:" + backup.getAbsolutePath();
            try (Connection bConn = sqliteDriver.connect(url, props)) {
                if (bConn == null) {
                    continue;
                }
                String srcPrefix = detectPrefixInBackup(bConn, livePrefix);
                if (srcPrefix == null) {
                    continue;
                }

                try (PreparedStatement ps = bConn.prepareStatement("SELECT * FROM " + srcPrefix + "clans");
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int oldClanId = rs.getInt("id");
                        String clanName = rs.getString("name");
                        String leaderStr = rs.getString("leader_uuid");
                        if (clanName == null || clanName.isBlank() || leaderStr == null || leaderStr.isBlank()) {
                            continue;
                        }
                        if (plugin.getClanManager().getClan(clanName) != null
                                || restoredClanNames.contains(clanName.toLowerCase(Locale.ROOT))) {
                            skippedExisting++;
                            continue;
                        }
                        UUID leaderUuid;
                        try {
                            leaderUuid = UUID.fromString(leaderStr);
                        } catch (IllegalArgumentException ex) {
                            continue;
                        }
                        if (plugin.getClanManager().getClanByPlayer(leaderUuid) != null
                                || restoredPlayerUuids.contains(leaderUuid)) {
                            skippedExisting++;
                            continue;
                        }

                        int[] counts = importSingleClanFromBackup(bConn, srcPrefix, oldClanId, rs, livePrefix, restoredPlayerUuids);
                        if (counts[0] > 0) {
                            restoredClans++;
                            restoredMembers += counts[1];
                            restoredClanNames.add(clanName.toLowerCase(Locale.ROOT));
                            restoredPlayerUuids.add(leaderUuid);
                        }
                    }
                }
            } catch (Exception ex) {
                plugin.getLogger().fine("[Clan-Restore] Backup '" + backup.getName() + "' uebersprungen: " + ex.getMessage());
            }
        }

        if (restoredClans > 0) {
            plugin.getClanManager().loadAllClans();
            if (plugin.getGlowManager() != null) {
                plugin.getGlowManager().setupAll();
            }
            plugin.getLogger().info("[Clan-Restore] " + restoredClans + " fehlende(r) Clan(s) ("
                    + restoredMembers + " Mitglieder) aus " + files.length + " Backup(s) wiederhergestellt.");
        }
        return new ClanRestoreResult(restoredClans, restoredMembers, skippedExisting, files.length);
    }

    private String detectPrefixInBackup(Connection bConn, String preferred) {
        for (String candidate : new String[]{preferred, "clan_", "ztone_"}) {
            try (Statement st = bConn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='" + candidate + "clans'")) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return candidate;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private int[] importSingleClanFromBackup(Connection bConn, String srcPrefix, int oldClanId, ResultSet clanRs,
                                             String livePrefix, Set<UUID> restoredPlayerUuids) {
        try (Connection liveConn = plugin.getDatabaseManager().getConnection()) {
            liveConn.setAutoCommit(false);
            try {
                int newClanId;
                String insClanSql = "INSERT INTO " + livePrefix + "clans "
                        + "(name, suffix, level, points, leader_uuid, created_at, join_type, icon, glow_enabled, glow_color, "
                        + "name_color, name_strikethrough, gradient_enabled, gradient_color_start, gradient_color_end, "
                        + "balance, bonus_warps, war_cooldown_until, wars_enabled, inactivity_exempt) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ins = liveConn.prepareStatement(insClanSql, Statement.RETURN_GENERATED_KEYS)) {
                    ins.setString(1, clanRs.getString("name"));
                    ins.setString(2, safeString(clanRs, "suffix", ""));
                    ins.setInt(3, safeInt(clanRs, "level", 1));
                    ins.setInt(4, safeInt(clanRs, "points", 0));
                    ins.setString(5, clanRs.getString("leader_uuid"));
                    ins.setLong(6, safeLong(clanRs, "created_at", System.currentTimeMillis()));
                    ins.setString(7, safeString(clanRs, "join_type", "INVITE"));
                    ins.setString(8, safeString(clanRs, "icon", "SHIELD"));
                    ins.setInt(9, safeInt(clanRs, "glow_enabled", 0));
                    ins.setString(10, safeString(clanRs, "glow_color", "WHITE"));
                    ins.setString(11, safeString(clanRs, "name_color", "&f"));
                    ins.setInt(12, safeInt(clanRs, "name_strikethrough", 0));
                    ins.setInt(13, safeInt(clanRs, "gradient_enabled", 0));
                    ins.setString(14, safeString(clanRs, "gradient_color_start", "#FF0000"));
                    ins.setString(15, safeString(clanRs, "gradient_color_end", "#0000FF"));
                    ins.setDouble(16, safeDouble(clanRs, "balance", 0.0));
                    ins.setInt(17, safeInt(clanRs, "bonus_warps", 0));
                    ins.setLong(18, safeLong(clanRs, "war_cooldown_until", 0L));
                    ins.setInt(19, safeInt(clanRs, "wars_enabled", 1));
                    ins.setInt(20, safeInt(clanRs, "inactivity_exempt", 0));
                    ins.executeUpdate();
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        if (!keys.next()) {
                            liveConn.rollback();
                            return new int[]{0, 0};
                        }
                        newClanId = keys.getInt(1);
                    }
                }

                // Raenge importieren & alte Rank-IDs -> neue Rank-IDs mappen
                Map<Integer, Integer> rankIdMap = new HashMap<>();
                int fallbackRankId = 0;
                try (PreparedStatement rps = bConn.prepareStatement("SELECT * FROM " + srcPrefix + "ranks WHERE clan_id = ?")) {
                    rps.setInt(1, oldClanId);
                    try (ResultSet rrs = rps.executeQuery()) {
                        while (rrs.next()) {
                            int oldRankId = rrs.getInt("id");
                            try (PreparedStatement insR = liveConn.prepareStatement(
                                    "INSERT INTO " + livePrefix + "ranks (clan_id, name, priority, permissions) VALUES (?, ?, ?, ?)",
                                    Statement.RETURN_GENERATED_KEYS)) {
                                insR.setInt(1, newClanId);
                                insR.setString(2, rrs.getString("name"));
                                insR.setInt(3, rrs.getInt("priority"));
                                insR.setString(4, rrs.getString("permissions"));
                                insR.executeUpdate();
                                try (ResultSet rkeys = insR.getGeneratedKeys()) {
                                    if (rkeys.next()) {
                                        int newRankId = rkeys.getInt(1);
                                        rankIdMap.put(oldRankId, newRankId);
                                        if (fallbackRankId == 0) fallbackRankId = newRankId;
                                    }
                                }
                            }
                        }
                    }
                }

                // Mitglieder importieren (nur Spieler, die aktuell in keinem anderen Clan sind)
                int memberCount = 0;
                long now = System.currentTimeMillis();
                try (PreparedStatement mps = bConn.prepareStatement("SELECT * FROM " + srcPrefix + "members WHERE clan_id = ?")) {
                    mps.setInt(1, oldClanId);
                    try (ResultSet mrs = mps.executeQuery()) {
                        while (mrs.next()) {
                            String uuidStr = mrs.getString("player_uuid");
                            UUID u;
                            try {
                                u = UUID.fromString(uuidStr);
                                if (plugin.getClanManager().getClanByPlayer(u) != null || restoredPlayerUuids.contains(u)) {
                                    continue;
                                }
                            } catch (IllegalArgumentException ex) {
                                continue;
                            }
                            int newRankId = rankIdMap.getOrDefault(mrs.getInt("rank_id"), fallbackRankId);
                            try (PreparedStatement insM = liveConn.prepareStatement(
                                    "INSERT OR IGNORE INTO " + livePrefix + "members (clan_id, player_uuid, rank_id, joined_at, last_seen) VALUES (?, ?, ?, ?, ?)")) {
                                insM.setInt(1, newClanId);
                                insM.setString(2, uuidStr);
                                insM.setInt(3, newRankId);
                                insM.setLong(4, safeLong(mrs, "joined_at", now));
                                insM.setLong(5, now);
                                if (insM.executeUpdate() > 0) {
                                    memberCount++;
                                    restoredPlayerUuids.add(u);
                                }
                            }
                        }
                    }
                }

                // Homes importieren
                try (PreparedStatement hps = bConn.prepareStatement("SELECT * FROM " + srcPrefix + "homes WHERE clan_id = ?")) {
                    hps.setInt(1, oldClanId);
                    try (ResultSet hrs = hps.executeQuery()) {
                        while (hrs.next()) {
                            try (PreparedStatement insH = liveConn.prepareStatement(
                                    "INSERT OR IGNORE INTO " + livePrefix + "homes (clan_id, name, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                                insH.setInt(1, newClanId);
                                insH.setString(2, hrs.getString("name"));
                                insH.setString(3, hrs.getString("world"));
                                insH.setDouble(4, hrs.getDouble("x"));
                                insH.setDouble(5, hrs.getDouble("y"));
                                insH.setDouble(6, hrs.getDouble("z"));
                                insH.setFloat(7, hrs.getFloat("yaw"));
                                insH.setFloat(8, hrs.getFloat("pitch"));
                                insH.executeUpdate();
                            }
                        }
                    }
                } catch (Exception ignored) {}

                // Warps importieren
                try (PreparedStatement wps = bConn.prepareStatement("SELECT * FROM " + srcPrefix + "warps WHERE clan_id = ?")) {
                    wps.setInt(1, oldClanId);
                    try (ResultSet wrs = wps.executeQuery()) {
                        while (wrs.next()) {
                            try (PreparedStatement insW = liveConn.prepareStatement(
                                    "INSERT OR IGNORE INTO " + livePrefix + "warps (clan_id, name, world, x, y, z, yaw, pitch, visible_to_allies) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                                insW.setInt(1, newClanId);
                                insW.setString(2, wrs.getString("name"));
                                insW.setString(3, wrs.getString("world"));
                                insW.setDouble(4, wrs.getDouble("x"));
                                insW.setDouble(5, wrs.getDouble("y"));
                                insW.setDouble(6, wrs.getDouble("z"));
                                insW.setFloat(7, wrs.getFloat("yaw"));
                                insW.setFloat(8, wrs.getFloat("pitch"));
                                insW.setInt(9, safeInt(wrs, "visible_to_allies", 0));
                                insW.executeUpdate();
                            }
                        }
                    }
                } catch (Exception ignored) {}

                // Clan-Truhe importieren
                try (PreparedStatement cps = bConn.prepareStatement("SELECT contents FROM " + srcPrefix + "chests WHERE clan_id = ?")) {
                    cps.setInt(1, oldClanId);
                    try (ResultSet crs = cps.executeQuery()) {
                        if (crs.next()) {
                            try (PreparedStatement insC = liveConn.prepareStatement(
                                    "INSERT OR REPLACE INTO " + livePrefix + "chests (clan_id, contents) VALUES (?, ?)")) {
                                insC.setInt(1, newClanId);
                                insC.setString(2, crs.getString("contents"));
                                insC.executeUpdate();
                            }
                        }
                    }
                } catch (Exception ignored) {}

                liveConn.commit();
                return new int[]{1, memberCount};
            } catch (Exception e) {
                try { liveConn.rollback(); } catch (Exception ignored) {}
                return new int[]{0, 0};
            } finally {
                try { liveConn.setAutoCommit(true); } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            return new int[]{0, 0};
        }
    }

    private static String safeString(ResultSet rs, String col, String def) {
        try { String v = rs.getString(col); return v != null ? v : def; } catch (Exception e) { return def; }
    }

    private static int safeInt(ResultSet rs, String col, int def) {
        try { return rs.getInt(col); } catch (Exception e) { return def; }
    }

    private static long safeLong(ResultSet rs, String col, long def) {
        try { return rs.getLong(col); } catch (Exception e) { return def; }
    }

    private static double safeDouble(ResultSet rs, String col, double def) {
        try { return rs.getDouble(col); } catch (Exception e) { return def; }
    }
}
