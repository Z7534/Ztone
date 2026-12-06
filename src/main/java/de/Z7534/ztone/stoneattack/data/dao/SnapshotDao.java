package de.Z7534.ztone.stoneattack.data.dao;

import de.Z7534.ztone.stoneattack.data.Database;
import de.Z7534.ztone.stoneattack.data.model.SnapshotRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SnapshotDao {

    public record CachedValue(double value, long periodStart) {}

    private final Database database;

    public SnapshotDao(Database database) {
        this.database = database;
    }

    private String upsertSnapshotSql() {
        if (database.isMariaDb()) {
            return """
                    INSERT INTO stoneattack_snapshots (uuid, last_name, leaderboard_type, period, base_value, period_start)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE last_name = VALUES(last_name),
                                            base_value = VALUES(base_value),
                                            period_start = VALUES(period_start)
                    """;
        }
        return """
                INSERT INTO stoneattack_snapshots (uuid, last_name, leaderboard_type, period, base_value, period_start)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(uuid, leaderboard_type, period)
                DO UPDATE SET last_name = excluded.last_name,
                              base_value = excluded.base_value,
                              period_start = excluded.period_start
                """;
    }

    public Map<UUID, SnapshotRecord> loadAll(String leaderboardType, String period) {
        Map<UUID, SnapshotRecord> result = new HashMap<>();
        String sql = "SELECT uuid, last_name, leaderboard_type, period, base_value, period_start "
                + "FROM stoneattack_snapshots WHERE leaderboard_type = ? AND period = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, leaderboardType);
            ps.setString(2, period);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    result.put(uuid, new SnapshotRecord(
                            uuid,
                            rs.getString("last_name"),
                            rs.getString("leaderboard_type"),
                            rs.getString("period"),
                            rs.getDouble("base_value"),
                            rs.getLong("period_start")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Laden der Snapshots", e);
        }
        return result;
    }

    public SnapshotRecord loadOne(UUID uuid, String leaderboardType, String period) {
        String sql = "SELECT last_name, base_value, period_start "
                + "FROM stoneattack_snapshots WHERE uuid = ? AND leaderboard_type = ? AND period = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, leaderboardType);
            ps.setString(3, period);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new SnapshotRecord(
                            uuid,
                            rs.getString("last_name"),
                            leaderboardType,
                            period,
                            rs.getDouble("base_value"),
                            rs.getLong("period_start")
                    );
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Laden eines einzelnen Snapshots", e);
        }
        return null;
    }

    public void upsert(SnapshotRecord record) {
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(upsertSnapshotSql())) {
            ps.setString(1, record.uuid().toString());
            ps.setString(2, record.lastName());
            ps.setString(3, record.leaderboardType());
            ps.setString(4, record.period());
            ps.setDouble(5, record.baseValue());
            ps.setLong(6, record.periodStart());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Speichern eines Snapshots", e);
        }
    }

    public void upsertBatch(Collection<SnapshotRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        try (Connection connection = database.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(upsertSnapshotSql())) {
                for (SnapshotRecord record : records) {
                    ps.setString(1, record.uuid().toString());
                    ps.setString(2, record.lastName());
                    ps.setString(3, record.leaderboardType());
                    ps.setString(4, record.period());
                    ps.setDouble(5, record.baseValue());
                    ps.setLong(6, record.periodStart());
                    ps.addBatch();
                }
                ps.executeBatch();
                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {}
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Batch-Speichern der Snapshots", e);
        }
    }

    public void deleteAll(String leaderboardType, String period) {
        String sql = "DELETE FROM stoneattack_snapshots WHERE leaderboard_type = ? AND period = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, leaderboardType);
            ps.setString(2, period);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Zuruecksetzen der Snapshots", e);
        }
    }

    public long getPeriodStart(String period) {
        String sql = "SELECT period_start FROM stoneattack_period_state WHERE period = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, period);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("period_start");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Lesen des Periodenstatus", e);
        }
        return -1L;
    }

    public void setPeriodStart(String period, long periodStart) {
        String sql = database.isMariaDb()
                ? """
                  INSERT INTO stoneattack_period_state (period, period_start) VALUES (?, ?)
                  ON DUPLICATE KEY UPDATE period_start = VALUES(period_start)
                  """
                : """
                  INSERT INTO stoneattack_period_state (period, period_start) VALUES (?, ?)
                  ON CONFLICT(period) DO UPDATE SET period_start = excluded.period_start
                  """;
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, period);
            ps.setLong(2, periodStart);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Speichern des Periodenstatus", e);
        }
    }

    public Map<UUID, String> loadAllKnownPlayers() {
        Map<UUID, String> result = new HashMap<>();
        String snapSql = "SELECT DISTINCT uuid, last_name FROM stoneattack_snapshots";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(snapSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    String name = rs.getString("last_name");
                    if (name != null && !name.isBlank() && !name.equals("???")) {
                        result.putIfAbsent(uuid, name);
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        } catch (SQLException ignored) {}

        String playersSql = "SELECT uuid, last_name FROM stoneattack_players";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(playersSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    String name = rs.getString("last_name");
                    if (name != null && !name.isBlank() && !name.equals("???")) {
                        result.put(uuid, name);
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        } catch (SQLException ignored) {}

        return result;
    }

    public void upsertPlayersBatch(Map<UUID, String> players) {
        if (players == null || players.isEmpty()) {
            return;
        }
        String sql = database.isMariaDb()
                ? """
                  INSERT INTO stoneattack_players (uuid, last_name) VALUES (?, ?)
                  ON DUPLICATE KEY UPDATE last_name = VALUES(last_name)
                  """
                : """
                  INSERT INTO stoneattack_players (uuid, last_name) VALUES (?, ?)
                  ON CONFLICT(uuid) DO UPDATE SET last_name = excluded.last_name
                  """;
        try (Connection connection = database.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                int count = 0;
                for (Map.Entry<UUID, String> entry : players.entrySet()) {
                    String name = entry.getValue();
                    if (name == null || name.isBlank() || name.equals("???")) {
                        continue;
                    }
                    ps.setString(1, entry.getKey().toString());
                    ps.setString(2, name);
                    ps.addBatch();
                    count++;
                }
                if (count > 0) {
                    ps.executeBatch();
                }
                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {}
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Speichern bekannter Spieler", e);
        }
    }

    public String getMeta(String key) {
        String sql = "SELECT meta_value FROM stoneattack_meta WHERE meta_key = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("meta_value");
                }
            }
        } catch (SQLException ignored) {}
        return null;
    }

    public void setMeta(String key, String value) {
        String sql = database.isMariaDb()
                ? """
                  INSERT INTO stoneattack_meta (meta_key, meta_value) VALUES (?, ?)
                  ON DUPLICATE KEY UPDATE meta_value = VALUES(meta_value)
                  """
                : """
                  INSERT INTO stoneattack_meta (meta_key, meta_value) VALUES (?, ?)
                  ON CONFLICT(meta_key) DO UPDATE SET meta_value = excluded.meta_value
                  """;
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Speichern von Metadaten (" + key + ")", e);
        }
    }

    public Map<UUID, CachedValue> loadCachedValues(String leaderboardType, String period) {
        Map<UUID, CachedValue> result = new HashMap<>();
        String sql = "SELECT uuid, cached_value, period_start FROM stoneattack_cached_values "
                + "WHERE leaderboard_type = ? AND period = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, leaderboardType);
            ps.setString(2, period);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        UUID uuid = UUID.fromString(rs.getString("uuid"));
                        result.put(uuid, new CachedValue(rs.getDouble("cached_value"), rs.getLong("period_start")));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        } catch (SQLException ignored) {}
        return result;
    }

    public void upsertCachedValuesBatch(String leaderboardType, String period, Map<UUID, Double> values, long periodStart) {
        if (values == null || values.isEmpty()) {
            return;
        }
        String sql = database.isMariaDb()
                ? """
                  INSERT INTO stoneattack_cached_values (uuid, leaderboard_type, period, cached_value, period_start)
                  VALUES (?, ?, ?, ?, ?)
                  ON DUPLICATE KEY UPDATE cached_value = VALUES(cached_value),
                                          period_start = VALUES(period_start)
                  """
                : """
                  INSERT INTO stoneattack_cached_values (uuid, leaderboard_type, period, cached_value, period_start)
                  VALUES (?, ?, ?, ?, ?)
                  ON CONFLICT(uuid, leaderboard_type, period)
                  DO UPDATE SET cached_value = excluded.cached_value,
                                period_start = excluded.period_start
                  """;
        try (Connection connection = database.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                int count = 0;
                for (Map.Entry<UUID, Double> entry : values.entrySet()) {
                    Double val = entry.getValue();
                    if (val == null || Double.isNaN(val) || Double.isInfinite(val)) {
                        continue;
                    }
                    ps.setString(1, entry.getKey().toString());
                    ps.setString(2, leaderboardType);
                    ps.setString(3, period);
                    ps.setDouble(4, val);
                    ps.setLong(5, periodStart);
                    ps.addBatch();
                    count++;
                }
                if (count > 0) {
                    ps.executeBatch();
                }
                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {}
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {}
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Speichern der Cache-Werte", e);
        }
    }

    public void deleteCachedValues(String leaderboardType, String period) {
        String sql = "DELETE FROM stoneattack_cached_values WHERE leaderboard_type = ? AND period = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, leaderboardType);
            ps.setString(2, period);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Fehler beim Loeschen der Cache-Werte", e);
        }
    }
}
