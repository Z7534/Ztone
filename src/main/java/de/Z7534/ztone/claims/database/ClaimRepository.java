package de.Z7534.ztone.claims.database;

import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.ChunkPos;
import de.Z7534.ztone.claims.model.TrustedPlayer;
import de.Z7534.ztone.claims.model.ClaimLogEntry;

import java.sql.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ClaimRepository {

    private final Database db;
    private final Logger logger;

    private record ClaimLogCandidate(long id, String name, String world, UUID ownerUuid, String playerName, long createdAt) {
    }

    public ClaimRepository(Database db, Logger logger) {
        this.db = db;
        this.logger = logger;
    }

    public void async(Runnable task) {
        db.runAsync(task);
    }

    public List<Claim> loadAll() {
        Map<Long, Claim> claims = new HashMap<>();

        synchronized (db) {
            try (Connection c = db.getConnection()) {
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM claims_claims")) {
                    while (rs.next()) {
                        long id = rs.getLong("id");
                        Claim claim = new Claim(id, UUID.fromString(rs.getString("owner_uuid")),
                                rs.getString("name"), rs.getString("world"));
                        claim.setVisitorPermissionMask(rs.getInt("visitor_perm_mask"));
                        claim.setCreatedAt(rs.getLong("created_at"));
                        try {
                            claim.setClanTrustEnabled(rs.getInt("clan_trust_enabled") == 1);
                        } catch (Exception ignored) {}
                        try {
                            claim.setClanPermissionMask(rs.getInt("clan_perm_mask"));
                        } catch (Exception ignored) {}
                        try {
                            claim.setAllyTrustEnabled(rs.getInt("ally_trust_enabled") == 1);
                        } catch (Exception ignored) {}
                        try {
                            claim.setAllyPermissionMask(rs.getInt("ally_perm_mask"));
                        } catch (Exception ignored) {}
                        try {
                            claim.setBanAll(rs.getInt("ban_all") == 1);
                        } catch (Exception ignored) {}
                        claims.put(id, claim);
                    }
                }
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM claims_chunks")) {
                    while (rs.next()) {
                        Claim claim = claims.get(rs.getLong("claim_id"));
                        if (claim != null) {
                            claim.chunks().add(new ChunkPos(claim.world(), rs.getInt("chunk_x"), rs.getInt("chunk_z")));
                        }
                    }
                }
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM claims_trust")) {
                    while (rs.next()) {
                        Claim claim = claims.get(rs.getLong("claim_id"));
                        if (claim != null) {
                            UUID uuid = UUID.fromString(rs.getString("player_uuid"));
                            claim.trusted().put(uuid, new TrustedPlayer(uuid, rs.getInt("perm_mask")));
                        }
                    }
                }
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM claims_bans")) {
                    while (rs.next()) {
                        Claim claim = claims.get(rs.getLong("claim_id"));
                        if (claim != null) {
                            claim.banned().add(UUID.fromString(rs.getString("player_uuid")));
                        }
                    }
                }
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM claims_managers")) {
                    while (rs.next()) {
                        Claim claim = claims.get(rs.getLong("claim_id"));
                        if (claim != null) {
                            claim.managers().add(UUID.fromString(rs.getString("player_uuid")));
                        }
                    }
                } catch (SQLException ignored) {}
            } catch (SQLException | IllegalArgumentException e) {
                logger.log(Level.SEVERE, "Fehler beim Laden der Claims", e);
            }
        }
        return new ArrayList<>(claims.values());
    }

    public long insertClaim(Claim claim) {
        String sql = "INSERT INTO claims_claims (owner_uuid, name, world, visitor_perm_mask, created_at, clan_trust_enabled, clan_perm_mask, ally_trust_enabled, ally_perm_mask, ban_all) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        synchronized (db) {
            long[] result = {-1};
            try {
                db.inTransaction(c -> {
                    long id;
                    try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, claim.owner().toString());
                        ps.setString(2, claim.name());
                        ps.setString(3, claim.world());
                        ps.setInt(4, claim.visitorPermissionMask());
                        ps.setLong(5, claim.createdAt());
                        ps.setInt(6, claim.isClanTrustEnabled() ? 1 : 0);
                        ps.setInt(7, claim.clanPermissionMask());
                        ps.setInt(8, claim.isAllyTrustEnabled() ? 1 : 0);
                        ps.setInt(9, claim.allyPermissionMask());
                        ps.setInt(10, claim.isBanAll() ? 1 : 0);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("Keine ID für den neuen Claim erhalten");
                            }
                            id = keys.getLong(1);
                        }
                    }
                    writeChunks(c, id, claim.chunks());
                    result[0] = id;
                });
                claim.setId(result[0]);
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Anlegen eines Claims", e);
                return -1;
            }
            return result[0];
        }
    }

    /**
     * Legt einen wiederhergestellten Claim inklusive Chunks, allen Trust-Rechten,
     * Managern und Bans atomar in einer Transaktion an.
     */
    public long insertClaimFull(Claim claim) {
        String sql = "INSERT INTO claims_claims (owner_uuid, name, world, visitor_perm_mask, created_at, clan_trust_enabled, clan_perm_mask, ally_trust_enabled, ally_perm_mask, ban_all) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        synchronized (db) {
            long[] result = {-1};
            try {
                db.inTransaction(c -> {
                    long id;
                    try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, claim.owner().toString());
                        ps.setString(2, claim.name());
                        ps.setString(3, claim.world());
                        ps.setInt(4, claim.visitorPermissionMask());
                        ps.setLong(5, claim.createdAt());
                        ps.setInt(6, claim.isClanTrustEnabled() ? 1 : 0);
                        ps.setInt(7, claim.clanPermissionMask());
                        ps.setInt(8, claim.isAllyTrustEnabled() ? 1 : 0);
                        ps.setInt(9, claim.allyPermissionMask());
                        ps.setInt(10, claim.isBanAll() ? 1 : 0);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("Keine ID für wiederhergestellten Claim erhalten");
                            }
                            id = keys.getLong(1);
                        }
                    }
                    writeChunks(c, id, claim.chunks());

                    if (!claim.trusted().isEmpty()) {
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO claims_trust (claim_id, player_uuid, perm_mask) VALUES (?, ?, ?)")) {
                            for (TrustedPlayer tp : claim.trusted().values()) {
                                ps.setLong(1, id);
                                ps.setString(2, tp.uuid().toString());
                                ps.setInt(3, tp.permissionMask());
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    }
                    if (!claim.managers().isEmpty()) {
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO claims_managers (claim_id, player_uuid) VALUES (?, ?)")) {
                            for (UUID mgr : claim.managers()) {
                                ps.setLong(1, id);
                                ps.setString(2, mgr.toString());
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    }
                    if (!claim.banned().isEmpty()) {
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO claims_bans (claim_id, player_uuid) VALUES (?, ?)")) {
                            for (UUID ban : claim.banned()) {
                                ps.setLong(1, id);
                                ps.setString(2, ban.toString());
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    }
                    result[0] = id;
                });
                claim.setId(result[0]);
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Wiederherstellen eines Claims", e);
                return -1;
            }
            return result[0];
        }
    }

    public void deleteClaim(long claimId) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("DELETE FROM claims_claims WHERE id = ?")) {
                ps.setLong(1, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Löschen eines Claims", e);
            }
        }
    }

    public void updateName(long claimId, String name) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET name = ? WHERE id = ?")) {
                ps.setString(1, name);
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Umbenennen eines Claims", e);
            }
        }
    }

    public void updateOwner(long claimId, UUID owner) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET owner_uuid = ? WHERE id = ?")) {
                ps.setString(1, owner.toString());
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Ändern des Besitzers", e);
            }
        }
    }

    /**
     * Uebertraegt einen Claim atomar an den virtuellen HIGHTEAM-Besitzer und entfernt
     * saemtliche spielerbezogenen Zugriffslisten (Trust, Manager, Bans) sowie Flags.
     */
    public void transferClaimToHighTeam(long claimId, UUID highTeamOwner) {
        synchronized (db) {
            try {
                db.inTransaction(c -> {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE claims_claims SET owner_uuid = ?, visitor_perm_mask = 0, "
                                    + "clan_trust_enabled = 0, clan_perm_mask = ?, ally_trust_enabled = 0, ally_perm_mask = ?, ban_all = 0 WHERE id = ?")) {
                        ps.setString(1, highTeamOwner.toString());
                        ps.setInt(2, de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK);
                        ps.setInt(3, de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK);
                        ps.setLong(4, claimId);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM claims_trust WHERE claim_id = ?")) {
                        ps.setLong(1, claimId);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM claims_managers WHERE claim_id = ?")) {
                        ps.setLong(1, claimId);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM claims_bans WHERE claim_id = ?")) {
                        ps.setLong(1, claimId);
                        ps.executeUpdate();
                    }
                });
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Übertragen eines inaktiven Claims an HIGHTEAM (Claim #" + claimId + ")", e);
            }
        }
    }

    public void updateVisitorMask(long claimId, int mask) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET visitor_perm_mask = ? WHERE id = ?")) {
                ps.setInt(1, mask);
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern der Besucherrechte", e);
            }
        }
    }

    public void replaceChunks(long claimId, Set<ChunkPos> chunks) {
        synchronized (db) {
            try {
                db.inTransaction(c -> writeChunks(c, claimId, chunks));
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern der Chunks", e);
            }
        }
    }

    private void writeChunks(Connection c, long claimId, Set<ChunkPos> chunks) throws SQLException {
        try (PreparedStatement del = c.prepareStatement("DELETE FROM claims_chunks WHERE claim_id = ?")) {
            del.setLong(1, claimId);
            del.executeUpdate();
        }
        try (PreparedStatement ins = c.prepareStatement(
                "INSERT INTO claims_chunks (claim_id, chunk_x, chunk_z) VALUES (?, ?, ?)")) {
            for (ChunkPos pos : chunks) {
                ins.setLong(1, claimId);
                ins.setInt(2, pos.x());
                ins.setInt(3, pos.z());
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    public void setTrust(long claimId, UUID player, int mask) {
        String sql = db.isMariaDb()
                ? "INSERT INTO claims_trust (claim_id, player_uuid, perm_mask) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE perm_mask = VALUES(perm_mask)"
                : "INSERT INTO claims_trust (claim_id, player_uuid, perm_mask) VALUES (?, ?, ?) ON CONFLICT(claim_id, player_uuid) DO UPDATE SET perm_mask = excluded.perm_mask";
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, claimId);
                ps.setString(2, player.toString());
                ps.setInt(3, mask);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern von Trust", e);
            }
        }
    }

    public void removeTrust(long claimId, UUID player) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "DELETE FROM claims_trust WHERE claim_id = ? AND player_uuid = ?")) {
                ps.setLong(1, claimId);
                ps.setString(2, player.toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Entfernen von Trust", e);
            }
        }
    }

    public void setBan(long claimId, UUID player) {
        String sql = db.isMariaDb()
                ? "INSERT IGNORE INTO claims_bans (claim_id, player_uuid) VALUES (?, ?)"
                : "INSERT OR IGNORE INTO claims_bans (claim_id, player_uuid) VALUES (?, ?)";
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, claimId);
                ps.setString(2, player.toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern eines Bans", e);
            }
        }
    }

    public void removeBan(long claimId, UUID player) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "DELETE FROM claims_bans WHERE claim_id = ? AND player_uuid = ?")) {
                ps.setLong(1, claimId);
                ps.setString(2, player.toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Entfernen eines Bans", e);
            }
        }
    }

    public void setClanTrust(long claimId, boolean enabled) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET clan_trust_enabled = ? WHERE id = ?")) {
                ps.setInt(1, enabled ? 1 : 0);
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern von Clan-Trust", e);
            }
        }
    }

    public void updateClanPermissionMask(long claimId, int mask) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET clan_perm_mask = ? WHERE id = ?")) {
                ps.setInt(1, mask);
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern der Clan-Trust-Rechte", e);
            }
        }
    }

    public void setAllyTrust(long claimId, boolean enabled) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET ally_trust_enabled = ? WHERE id = ?")) {
                ps.setInt(1, enabled ? 1 : 0);
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern von Allianz-Trust", e);
            }
        }
    }

    public void updateAllyPermissionMask(long claimId, int mask) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET ally_perm_mask = ? WHERE id = ?")) {
                ps.setInt(1, mask);
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern der Allianz-Trust-Rechte", e);
            }
        }
    }

    public void setBanAll(long claimId, boolean enabled) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE claims_claims SET ban_all = ? WHERE id = ?")) {
                ps.setInt(1, enabled ? 1 : 0);
                ps.setLong(2, claimId);
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern von Ban-All", e);
            }
        }
    }

    public void setManager(long claimId, UUID player) {
        String sql = db.isMariaDb()
                ? "INSERT IGNORE INTO claims_managers (claim_id, player_uuid) VALUES (?, ?)"
                : "INSERT OR IGNORE INTO claims_managers (claim_id, player_uuid) VALUES (?, ?)";
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, claimId);
                ps.setString(2, player.toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern eines Truster/Managers", e);
            }
        }
    }

    public void removeManager(long claimId, UUID player) {
        synchronized (db) {
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "DELETE FROM claims_managers WHERE claim_id = ? AND player_uuid = ?")) {
                ps.setLong(1, claimId);
                ps.setString(2, player.toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Entfernen eines Truster/Managers", e);
            }
        }
    }

    public void insertLog(Long claimId, String claimName, String world, UUID playerUuid, String playerName,
                          String action, String details, Collection<ChunkPos> chunks) {
        synchronized (db) {
            try (Connection c = db.getConnection()) {
                insertLogInternal(c, claimId, claimName, world, playerUuid, playerName, action, details, System.currentTimeMillis(), chunks);
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Speichern eines Claim-Logs", e);
            }
        }
    }

    public void logAsync(Long claimId, String claimName, String world, UUID playerUuid, String playerName,
                         String action, String details, Collection<ChunkPos> chunks) {
        final Set<ChunkPos> chunkCopy = (chunks != null && !chunks.isEmpty()) ? new HashSet<>(chunks) : Collections.emptySet();
        async(() -> insertLog(claimId, claimName, world, playerUuid, playerName, action, details, chunkCopy));
    }

    private void insertLogInternal(Connection c, Long claimId, String claimName, String world,
                                   UUID playerUuid, String playerName, String action,
                                   String details, long timestamp, Collection<ChunkPos> chunks) {
        String insertLogSql = "INSERT INTO claims_logs (claim_id, claim_name, world, player_uuid, player_name, action, timestamp, details) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(insertLogSql, Statement.RETURN_GENERATED_KEYS)) {
            if (claimId != null && claimId > 0) {
                ps.setLong(1, claimId);
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, claimName != null ? claimName : "Unbekannt");
            ps.setString(3, world != null ? world : "world");
            ps.setString(4, playerUuid != null ? playerUuid.toString() : "");
            ps.setString(5, playerName != null ? playerName : "Unbekannt");
            ps.setString(6, action != null ? action : "CLAIM");
            ps.setLong(7, timestamp > 0 ? timestamp : System.currentTimeMillis());
            ps.setString(8, details != null ? details : "");
            ps.executeUpdate();

            long logId = -1;
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    logId = rs.getLong(1);
                }
            }

            if (logId > 0 && chunks != null && !chunks.isEmpty()) {
                String chunkSql = "INSERT INTO claims_log_chunks (log_id, chunk_x, chunk_z) VALUES (?, ?, ?)";
                try (PreparedStatement cps = c.prepareStatement(chunkSql)) {
                    for (ChunkPos pos : chunks) {
                        cps.setLong(1, logId);
                        cps.setInt(2, pos.x());
                        cps.setInt(3, pos.z());
                        cps.addBatch();
                    }
                    cps.executeBatch();
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Fehler beim Speichern eines Claim-Logs", e);
        }
    }

    public void migrateExistingClaimsToLogs() {
        synchronized (db) {
            String checkSql = """
                SELECT c.id, c.owner_uuid, c.name, c.world, c.created_at, p.name AS player_name
                FROM claims_claims c
                LEFT JOIN claims_players p ON c.owner_uuid = p.uuid
                WHERE NOT EXISTS (SELECT 1 FROM claims_logs l WHERE l.claim_id = c.id)
                """;
            try (Connection c = db.getConnection()) {
                List<ClaimLogCandidate> candidates = new ArrayList<>();
                try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(checkSql)) {
                    while (rs.next()) {
                        long id = rs.getLong("id");
                        String ownerStr = rs.getString("owner_uuid");
                        String name = rs.getString("name");
                        String world = rs.getString("world");
                        long createdAt = rs.getLong("created_at");
                        String playerName = rs.getString("player_name");
                        UUID ownerUuid = null;
                        try {
                            ownerUuid = UUID.fromString(ownerStr);
                        } catch (Exception ignored) {}
                        if (playerName == null || playerName.isBlank()) {
                            if (de.Z7534.ztone.claims.manager.ClaimManager.isHighTeamOwner(ownerUuid)) {
                                playerName = de.Z7534.ztone.claims.manager.ClaimManager.HIGHTEAM_OWNER_NAME;
                            } else if (ownerUuid != null) {
                                org.bukkit.OfflinePlayer op = org.bukkit.Bukkit.getOfflinePlayer(ownerUuid);
                                playerName = op.getName() != null ? op.getName() : ownerStr;
                            } else {
                                playerName = ownerStr;
                            }
                        }
                        candidates.add(new ClaimLogCandidate(id, name, world, ownerUuid, playerName, createdAt));
                    }
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Fehler beim Abfragen bestehender Claims für Log-Migration", e);
                    return;
                }

                if (candidates.isEmpty()) {
                    return;
                }

                int count = 0;
                for (ClaimLogCandidate cand : candidates) {
                    Set<ChunkPos> chunks = new HashSet<>();
                    try (PreparedStatement ps = c.prepareStatement("SELECT chunk_x, chunk_z FROM claims_chunks WHERE claim_id = ?")) {
                        ps.setLong(1, cand.id);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                chunks.add(new ChunkPos(cand.world, rs.getInt("chunk_x"), rs.getInt("chunk_z")));
                            }
                        }
                    } catch (SQLException e) {
                        logger.warning("Konnte Chunks für Claim ID " + cand.id + " nicht laden: " + e.getMessage());
                    }

                    long ts = cand.createdAt > 0 ? cand.createdAt : System.currentTimeMillis();
                    String details = "Initialer Claim aus Datenbank extrahiert (" + chunks.size() + " Chunks)";
                    insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid != null ? cand.ownerUuid : UUID.randomUUID(), cand.playerName, "CLAIM", details, ts, chunks);
                    count++;
                }
                if (count > 0) {
                    logger.info("Claims-Log: " + count + " bestehende Claims erfolgreich in die Log-Datenbank migriert.");
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler bei der Log-Migration bestehender Claims", e);
            }
        }
    }

    /**
     * Einmalige, idempotente Migration bestehender Trust-, Manager-, Ban-, Clan-/Allianz-Trust-
     * und Besucher-Rechte in {@code claims_logs}, sodass auch Bestandsdaten im Verlauf erscheinen.
     */
    public int migrateExistingAccessToLogs() {
        int migratedEntries = 0;
        synchronized (db) {
            String checkSql = """
                SELECT c.id, c.owner_uuid, c.name, c.world, c.visitor_perm_mask,
                       c.clan_trust_enabled, c.clan_perm_mask, c.ally_trust_enabled, c.ally_perm_mask,
                       c.ban_all, c.created_at
                FROM claims_claims c
                WHERE NOT EXISTS (
                    SELECT 1 FROM claims_logs l
                    WHERE l.claim_id = c.id
                      AND l.action IN (
                          'TRUST_ADD', 'TRUST_REMOVE', 'TRUST_PERMS',
                          'MANAGER_ADD', 'MANAGER_REMOVE',
                          'CLAN_TRUST', 'ALLY_TRUST', 'VISITOR_PERMS',
                          'BAN_ADD', 'BAN_REMOVE', 'BAN_ALL'
                      )
                )
                """;
            try (Connection c = db.getConnection()) {
                Map<String, String> playerNames = new HashMap<>();
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT uuid, name FROM claims_players")) {
                    while (rs.next()) {
                        String u = rs.getString("uuid");
                        String n = rs.getString("name");
                        if (u != null && n != null && !n.isBlank()) {
                            playerNames.put(u, n);
                        }
                    }
                } catch (SQLException ignored) {}

                record AccessMigrationCandidate(long id, UUID ownerUuid, String ownerName, String name, String world,
                                                int visitorMask, boolean clanTrust, int clanMask,
                                                boolean allyTrust, int allyMask, boolean banAll) {}

                List<AccessMigrationCandidate> candidates = new ArrayList<>();
                try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(checkSql)) {
                    while (rs.next()) {
                        long id = rs.getLong("id");
                        String ownerStr = rs.getString("owner_uuid");
                        UUID ownerUuid = null;
                        try {
                            ownerUuid = UUID.fromString(ownerStr);
                        } catch (Exception ignored) {}
                        String ownerName = resolveNameFromMap(ownerUuid, ownerStr, playerNames);
                        String name = rs.getString("name");
                        String world = rs.getString("world");
                        int visitorMask = rs.getInt("visitor_perm_mask");
                        boolean clanTrust = rs.getInt("clan_trust_enabled") == 1;
                        int clanMask = de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK;
                        try { clanMask = rs.getInt("clan_perm_mask"); } catch (SQLException ignored) {}
                        boolean allyTrust = rs.getInt("ally_trust_enabled") == 1;
                        int allyMask = de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK;
                        try { allyMask = rs.getInt("ally_perm_mask"); } catch (SQLException ignored) {}
                        boolean banAll = rs.getInt("ban_all") == 1;
                        candidates.add(new AccessMigrationCandidate(id, ownerUuid, ownerName, name, world,
                                visitorMask, clanTrust, clanMask, allyTrust, allyMask, banAll));
                    }
                }

                if (candidates.isEmpty()) {
                    return 0;
                }

                long now = System.currentTimeMillis();
                for (AccessMigrationCandidate cand : candidates) {
                    List<Map.Entry<String, Integer>> trusts = new ArrayList<>();
                    try (PreparedStatement ps = c.prepareStatement("SELECT player_uuid, perm_mask FROM claims_trust WHERE claim_id = ?")) {
                        ps.setLong(1, cand.id);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                trusts.add(Map.entry(rs.getString("player_uuid"), rs.getInt("perm_mask")));
                            }
                        }
                    }

                    List<String> managers = new ArrayList<>();
                    try (PreparedStatement ps = c.prepareStatement("SELECT player_uuid FROM claims_managers WHERE claim_id = ?")) {
                        ps.setLong(1, cand.id);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                managers.add(rs.getString("player_uuid"));
                            }
                        }
                    } catch (SQLException ignored) {}

                    List<String> bans = new ArrayList<>();
                    try (PreparedStatement ps = c.prepareStatement("SELECT player_uuid FROM claims_bans WHERE claim_id = ?")) {
                        ps.setLong(1, cand.id);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                bans.add(rs.getString("player_uuid"));
                            }
                        }
                    }

                    for (var entry : trusts) {
                        UUID tUuid = parseUuidOrNull(entry.getKey());
                        String tName = resolveNameFromMap(tUuid, entry.getKey(), playerNames);
                        String details = "Spieler " + tName + " (Bestand übernommen) — Rechte: "
                                + de.Z7534.ztone.claims.model.ClaimPermission.formatMask(entry.getValue());
                        insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid, cand.ownerName,
                                "TRUST_ADD", details, now, Collections.emptySet());
                        migratedEntries++;
                    }
                    for (String mgrStr : managers) {
                        UUID mUuid = parseUuidOrNull(mgrStr);
                        String mName = resolveNameFromMap(mUuid, mgrStr, playerNames);
                        String details = "Spieler " + mName + " als Truster/Co-Owner (Bestand übernommen)";
                        insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid, cand.ownerName,
                                "MANAGER_ADD", details, now, Collections.emptySet());
                        migratedEntries++;
                    }
                    if (cand.clanTrust) {
                        String details = "Clan-Trust aktiv (Bestand übernommen) — Rechte: "
                                + de.Z7534.ztone.claims.model.ClaimPermission.formatMask(cand.clanMask);
                        insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid, cand.ownerName,
                                "CLAN_TRUST", details, now, Collections.emptySet());
                        migratedEntries++;
                    }
                    if (cand.allyTrust) {
                        String details = "Allianz-Trust aktiv (Bestand übernommen) — Rechte: "
                                + de.Z7534.ztone.claims.model.ClaimPermission.formatMask(cand.allyMask);
                        insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid, cand.ownerName,
                                "ALLY_TRUST", details, now, Collections.emptySet());
                        migratedEntries++;
                    }
                    if (cand.visitorMask != 0) {
                        String details = "Besucher-Rechte aktiv (Bestand übernommen) — Rechte: "
                                + de.Z7534.ztone.claims.model.ClaimPermission.formatMask(cand.visitorMask);
                        insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid, cand.ownerName,
                                "VISITOR_PERMS", details, now, Collections.emptySet());
                        migratedEntries++;
                    }
                    for (String banStr : bans) {
                        UUID bUuid = parseUuidOrNull(banStr);
                        String bName = resolveNameFromMap(bUuid, banStr, playerNames);
                        String details = "Spieler " + bName + " gebannt (Bestand übernommen)";
                        insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid, cand.ownerName,
                                "BAN_ADD", details, now, Collections.emptySet());
                        migratedEntries++;
                    }
                    if (cand.banAll) {
                        String details = "Alle Fremden gebannt / Ban-All aktiv (Bestand übernommen)";
                        insertLogInternal(c, cand.id, cand.name, cand.world, cand.ownerUuid, cand.ownerName,
                                "BAN_ALL", details, now, Collections.emptySet());
                        migratedEntries++;
                    }
                }

                if (migratedEntries > 0) {
                    logger.info("Claims-Log: " + migratedEntries + " bestehende Trust-/Ban-/Rechte-Einträge erfolgreich in den Verlauf übernommen.");
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler bei der Bestands-Migration für Trust-/Ban-Logs", e);
            }
        }
        return migratedEntries;
    }

    private UUID parseUuidOrNull(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private String resolveNameFromMap(UUID uuid, String rawUuid, Map<String, String> playerNames) {
        if (uuid != null && de.Z7534.ztone.claims.manager.ClaimManager.isHighTeamOwner(uuid)) {
            return de.Z7534.ztone.claims.manager.ClaimManager.HIGHTEAM_OWNER_NAME;
        }
        if (rawUuid != null) {
            String mapped = playerNames.get(rawUuid);
            if (mapped != null && !mapped.isBlank()) {
                return mapped;
            }
        }
        if (uuid != null && org.bukkit.Bukkit.getServer() != null) {
            org.bukkit.OfflinePlayer op = org.bukkit.Bukkit.getOfflinePlayer(uuid);
            if (op.getName() != null && !op.getName().isBlank()) {
                return op.getName();
            }
        }
        return rawUuid != null ? rawUuid : "Unbekannt";
    }

    public List<ClaimLogEntry> getLogsForLocation(String world, int chunkX, int chunkZ, Long claimId, int limit) {
        List<ClaimLogEntry> list = new ArrayList<>();
        synchronized (db) {
            String sql;
            if (claimId != null && claimId > 0) {
                sql = """
                    SELECT DISTINCT l.id, l.claim_id, l.claim_name, l.world, l.player_uuid, l.player_name, l.action, l.timestamp, l.details
                    FROM claims_logs l
                    LEFT JOIN claims_log_chunks c ON l.id = c.log_id
                    WHERE l.claim_id = ? OR (l.world = ? AND c.chunk_x = ? AND c.chunk_z = ?)
                    ORDER BY l.timestamp DESC, l.id DESC
                    LIMIT ?
                    """;
            } else {
                sql = """
                    SELECT DISTINCT l.id, l.claim_id, l.claim_name, l.world, l.player_uuid, l.player_name, l.action, l.timestamp, l.details
                    FROM claims_logs l
                    JOIN claims_log_chunks c ON l.id = c.log_id
                    WHERE l.world = ? AND c.chunk_x = ? AND c.chunk_z = ?
                    ORDER BY l.timestamp DESC, l.id DESC
                    LIMIT ?
                    """;
            }
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                if (claimId != null && claimId > 0) {
                    ps.setLong(1, claimId);
                    ps.setString(2, world);
                    ps.setInt(3, chunkX);
                    ps.setInt(4, chunkZ);
                    ps.setInt(5, limit);
                } else {
                    ps.setString(1, world);
                    ps.setInt(2, chunkX);
                    ps.setInt(3, chunkZ);
                    ps.setInt(4, limit);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(readLogRow(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Abrufen der Claim-Logs", e);
            }
        }
        return list;
    }

    public List<ClaimLogEntry> getLogsForClaim(long claimId, int limit) {
        return getLogsForClaim(claimId, null, limit);
    }

    public List<ClaimLogEntry> getLogsForClaim(long claimId, Collection<String> actions, int limit) {
        List<ClaimLogEntry> list = new ArrayList<>();
        synchronized (db) {
            StringBuilder sql = new StringBuilder("""
                SELECT l.id, l.claim_id, l.claim_name, l.world, l.player_uuid, l.player_name, l.action, l.timestamp, l.details
                FROM claims_logs l
                WHERE l.claim_id = ?
                """);
            List<String> actionList = (actions != null && !actions.isEmpty()) ? new ArrayList<>(actions) : Collections.emptyList();
            if (!actionList.isEmpty()) {
                sql.append(" AND l.action IN (");
                for (int i = 0; i < actionList.size(); i++) {
                    if (i > 0) sql.append(',');
                    sql.append('?');
                }
                sql.append(')');
            }
            sql.append(" ORDER BY l.timestamp DESC, l.id DESC LIMIT ?");
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql.toString())) {
                int idx = 1;
                ps.setLong(idx++, claimId);
                for (String act : actionList) {
                    ps.setString(idx++, act);
                }
                ps.setInt(idx, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(readLogRow(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Abrufen der Claim-Logs für Claim ID " + claimId, e);
            }
        }
        return list;
    }

    public record InactivityDeleteRecord(long logId, Long oldClaimId, String claimName, String world,
                                         UUID ownerUuid, long deletedAt, Set<ChunkPos> chunks) {
    }

    /**
     * Liest alle durch {@code InactivityCleanup} geloeschten Claims inkl. ihrer geloggten Chunks aus {@code claims_logs}.
     * Bei {@code includeVerifiedAuto == false} werden nur Alt-Loeschungen ({@code InactivityCleanup}) erfasst,
     * sodass zukuenftige verifizierte Auto-Cleanups ({@code AutoInactivityCleanup}) beim naechsten Neustart
     * nicht erneut automatisch wiederhergestellt werden.
     */
    public List<InactivityDeleteRecord> findInactivityDeletedLogs(boolean includeVerifiedAuto) {
        List<InactivityDeleteRecord> result = new ArrayList<>();
        synchronized (db) {
            String sql = includeVerifiedAuto
                    ? """
                        SELECT id, claim_id, claim_name, world, player_uuid, timestamp
                        FROM claims_logs
                        WHERE player_name IN ('InactivityCleanup', 'AutoInactivityCleanup') AND action = 'DELETE'
                        ORDER BY timestamp ASC, id ASC
                        """
                    : """
                        SELECT id, claim_id, claim_name, world, player_uuid, timestamp
                        FROM claims_logs
                        WHERE player_name = 'InactivityCleanup' AND action = 'DELETE'
                        ORDER BY timestamp ASC, id ASC
                        """;
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long logId = rs.getLong("id");
                    long rawClaimId = rs.getLong("claim_id");
                    Long oldClaimId = rs.wasNull() ? null : rawClaimId;
                    String claimName = rs.getString("claim_name");
                    String world = rs.getString("world");
                    String uuidStr = rs.getString("player_uuid");
                    long ts = rs.getLong("timestamp");
                    UUID ownerUuid = null;
                    try {
                        if (uuidStr != null && !uuidStr.isBlank()) {
                            ownerUuid = UUID.fromString(uuidStr);
                        }
                    } catch (IllegalArgumentException ignored) {}
                    if (ownerUuid == null || world == null || world.isBlank()) {
                        continue;
                    }
                    Set<ChunkPos> chunks = new LinkedHashSet<>();
                    try (PreparedStatement cps = c.prepareStatement(
                            "SELECT chunk_x, chunk_z FROM claims_log_chunks WHERE log_id = ?")) {
                        cps.setLong(1, logId);
                        try (ResultSet crs = cps.executeQuery()) {
                            while (crs.next()) {
                                chunks.add(new ChunkPos(world, crs.getInt("chunk_x"), crs.getInt("chunk_z")));
                            }
                        }
                    }
                    result.add(new InactivityDeleteRecord(logId, oldClaimId,
                            claimName != null && !claimName.isBlank() ? claimName : "Claim",
                            world, ownerUuid, ts, chunks));
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Auslesen der InactivityCleanup-Logs", e);
            }
        }
        return result;
    }

    /**
     * Liefert alle {@code log_id}-Marker (gespeichert als {@code claim_id} bei {@code action = 'INACTIVITY_RESTORE'}),
     * die bereits wiederhergestellt wurden.
     */
    public Set<Long> findAlreadyRestoredLogIds() {
        Set<Long> ids = new HashSet<>();
        synchronized (db) {
            String sql = "SELECT claim_id FROM claims_logs WHERE action = 'INACTIVITY_RESTORE' AND claim_id IS NOT NULL";
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("claim_id"));
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Pruefen bereits wiederhergestellter Inactivity-Logs", e);
            }
        }
        return ids;
    }

    public record RestoredClaimRef(long deleteLogId, Long oldClaimId, long newClaimId, UUID ownerUuid) {
    }

    /**
     * Findet Claims, die zuvor nur aus dem Claim-Log (ohne Backup-Rechte) wiederhergestellt wurden
     * und noch nicht ueber {@code INACTIVITY_RIGHTS_SYNC} mit Backup-Rechten abgeglichen wurden.
     */
    public List<RestoredClaimRef> findLogRestoredClaimsNeedingRightsSync() {
        List<RestoredClaimRef> result = new ArrayList<>();
        java.util.regex.Pattern newIdPattern = java.util.regex.Pattern.compile("neue Claim-ID #(\\d+)");
        synchronized (db) {
            Set<Long> alreadySynced = new HashSet<>();
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT claim_id FROM claims_logs WHERE action = 'INACTIVITY_RIGHTS_SYNC' AND claim_id IS NOT NULL");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    alreadySynced.add(rs.getLong("claim_id"));
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Pruefen bereits synchronisierter Claim-Rechte", e);
            }

            String sql = """
                SELECT r.claim_id AS del_log_id, r.details, d.claim_id AS old_claim_id, d.player_uuid
                FROM claims_logs r
                JOIN claims_logs d ON d.id = r.claim_id
                WHERE r.action = 'INACTIVITY_RESTORE'
                  AND r.details LIKE 'Wiederhergestellt aus Claim-Log%'
                ORDER BY r.id ASC
                """;
            try (Connection c = db.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long delLogId = rs.getLong("del_log_id");
                    if (alreadySynced.contains(delLogId)) {
                        continue;
                    }
                    long rawOldId = rs.getLong("old_claim_id");
                    Long oldClaimId = rs.wasNull() ? null : rawOldId;
                    String details = rs.getString("details");
                    String uuidStr = rs.getString("player_uuid");
                    if (oldClaimId == null || details == null || uuidStr == null || uuidStr.isBlank()) {
                        continue;
                    }
                    var m = newIdPattern.matcher(details);
                    if (!m.find()) {
                        continue;
                    }
                    long newClaimId = Long.parseLong(m.group(1));
                    try {
                        UUID owner = UUID.fromString(uuidStr);
                        result.add(new RestoredClaimRef(delLogId, oldClaimId, newClaimId, owner));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Laden der Claim-Rechte-Sync-Kandidaten", e);
            }
        }
        return result;
    }

    /**
     * Uebertraegt fehlende Rechte (Trust, Manager, Bans, Visitor-Flags, Clan-/Ally-Trust, Ban-All)
     * aus einem Backup-Snapshot atomar in einen bereits wiederhergestellten Claim.
     */
    public int[] applyBackupRightsToClaim(Claim liveClaim, Claim backupSnapshot) {
        int addedTrust = 0;
        int addedManagers = 0;
        int addedBans = 0;

        liveClaim.setVisitorPermissionMask(backupSnapshot.visitorPermissionMask());
        liveClaim.setClanTrustEnabled(backupSnapshot.isClanTrustEnabled());
        liveClaim.setClanPermissionMask(backupSnapshot.clanPermissionMask());
        liveClaim.setAllyTrustEnabled(backupSnapshot.isAllyTrustEnabled());
        liveClaim.setAllyPermissionMask(backupSnapshot.allyPermissionMask());
        liveClaim.setBanAll(backupSnapshot.isBanAll());

        List<TrustedPlayer> trustToWrite = new ArrayList<>();
        for (TrustedPlayer tp : backupSnapshot.trusted().values()) {
            if (tp.uuid().equals(liveClaim.owner()) || liveClaim.banned().contains(tp.uuid())) {
                continue;
            }
            TrustedPlayer existing = liveClaim.trusted().get(tp.uuid());
            if (existing == null) {
                TrustedPlayer copy = new TrustedPlayer(tp.uuid(), tp.permissionMask());
                liveClaim.trusted().put(tp.uuid(), copy);
                trustToWrite.add(copy);
                addedTrust++;
            } else {
                int merged = existing.permissionMask() | tp.permissionMask();
                if (merged != existing.permissionMask()) {
                    existing.setPermissionMask(merged);
                    trustToWrite.add(existing);
                    addedTrust++;
                }
            }
        }

        List<UUID> managersToWrite = new ArrayList<>();
        for (UUID mgr : backupSnapshot.managers()) {
            if (!mgr.equals(liveClaim.owner()) && liveClaim.managers().add(mgr)) {
                managersToWrite.add(mgr);
                addedManagers++;
            }
        }

        List<UUID> bansToWrite = new ArrayList<>();
        for (UUID ban : backupSnapshot.banned()) {
            if (!ban.equals(liveClaim.owner()) && liveClaim.banned().add(ban)) {
                liveClaim.trusted().remove(ban);
                bansToWrite.add(ban);
                addedBans++;
            }
        }

        long id = liveClaim.id();
        String trustSql = db.isMariaDb()
                ? "INSERT INTO claims_trust (claim_id, player_uuid, perm_mask) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE perm_mask = VALUES(perm_mask)"
                : "INSERT INTO claims_trust (claim_id, player_uuid, perm_mask) VALUES (?, ?, ?) ON CONFLICT(claim_id, player_uuid) DO UPDATE SET perm_mask = excluded.perm_mask";
        String mgrSql = db.isMariaDb()
                ? "INSERT IGNORE INTO claims_managers (claim_id, player_uuid) VALUES (?, ?)"
                : "INSERT OR IGNORE INTO claims_managers (claim_id, player_uuid) VALUES (?, ?)";
        String banSql = db.isMariaDb()
                ? "INSERT IGNORE INTO claims_bans (claim_id, player_uuid) VALUES (?, ?)"
                : "INSERT OR IGNORE INTO claims_bans (claim_id, player_uuid) VALUES (?, ?)";

        synchronized (db) {
            try {
                db.inTransaction(c -> {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE claims_claims SET visitor_perm_mask = ?, clan_trust_enabled = ?, clan_perm_mask = ?, ally_trust_enabled = ?, ally_perm_mask = ?, ban_all = ? WHERE id = ?")) {
                        ps.setInt(1, liveClaim.visitorPermissionMask());
                        ps.setInt(2, liveClaim.isClanTrustEnabled() ? 1 : 0);
                        ps.setInt(3, liveClaim.clanPermissionMask());
                        ps.setInt(4, liveClaim.isAllyTrustEnabled() ? 1 : 0);
                        ps.setInt(5, liveClaim.allyPermissionMask());
                        ps.setInt(6, liveClaim.isBanAll() ? 1 : 0);
                        ps.setLong(7, id);
                        ps.executeUpdate();
                    }
                    if (!trustToWrite.isEmpty()) {
                        try (PreparedStatement ps = c.prepareStatement(trustSql)) {
                            for (TrustedPlayer tp : trustToWrite) {
                                ps.setLong(1, id);
                                ps.setString(2, tp.uuid().toString());
                                ps.setInt(3, tp.permissionMask());
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    }
                    if (!managersToWrite.isEmpty()) {
                        try (PreparedStatement ps = c.prepareStatement(mgrSql)) {
                            for (UUID mgr : managersToWrite) {
                                ps.setLong(1, id);
                                ps.setString(2, mgr.toString());
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    }
                    if (!bansToWrite.isEmpty()) {
                        try (PreparedStatement ps = c.prepareStatement(banSql)) {
                            for (UUID ban : bansToWrite) {
                                ps.setLong(1, id);
                                ps.setString(2, ban.toString());
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    }
                });
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Fehler beim Nachsynchronisieren der Claim-Rechte fuer Claim #" + id, e);
            }
        }
        return new int[]{addedTrust, addedManagers, addedBans};
    }

    private ClaimLogEntry readLogRow(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long cId = rs.getLong("claim_id");
        Long claimIdObj = rs.wasNull() ? null : cId;
        String claimName = rs.getString("claim_name");
        String w = rs.getString("world");
        String uuidStr = rs.getString("player_uuid");
        UUID uuid = null;
        try {
            if (uuidStr != null && !uuidStr.isBlank()) {
                uuid = UUID.fromString(uuidStr);
            }
        } catch (Exception ignored) {}
        String playerName = rs.getString("player_name");
        String action = rs.getString("action");
        long ts = rs.getLong("timestamp");
        String details = rs.getString("details");
        return new ClaimLogEntry(id, claimIdObj, claimName, w, uuid, playerName, action, ts, details);
    }
}
