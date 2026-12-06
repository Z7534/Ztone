package de.Z7534.ztone.stoneattack.data;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import de.Z7534.ztone.clansystem.storage.StorageType;
import de.Z7534.ztone.stoneattack.Stoneattack;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    private final Stoneattack plugin;
    private HikariDataSource ownDataSource;
    private boolean mariaDb = false;

    public Database(Stoneattack plugin) {
        this.plugin = plugin;
    }

    public boolean isMariaDb() {
        return mariaDb;
    }

    public void connect() {
        if (plugin.getPlugin().getDatabaseManager() != null &&
                plugin.getPlugin().getDatabaseManager().getDialect() != null &&
                plugin.getPlugin().getDatabaseManager().getDialect().type() == StorageType.MARIADB) {
            this.mariaDb = true;
            ownDataSource = plugin.getPlugin().getDatabaseManager().getDataSource();
            if (ownDataSource == null) {
                plugin.getLogger().warning("Zentrale MariaDB-Datenbank nicht verfuegbar - Tabellen fuer StoneAttack konnten nicht geprueft werden.");
                return;
            }
            initSchema();
            return;
        }

        this.mariaDb = false;

        File dataDir = new File(plugin.getDataFolder(), "data");
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }

        File targetFile = new File(dataDir, "leaderboard.db");

        File parentFolder = plugin.getDataFolder().getParentFile();
        File[] candidates = new File[] {
                new File(dataDir, "leaderboard.db"),
                new File(plugin.getDataFolder(), "leaderboard.db"),
                parentFolder != null ? new File(parentFolder, "Stoneattack/data/leaderboard.db") : null,
                parentFolder != null ? new File(parentFolder, "Stoneattack/leaderboard.db") : null,
                parentFolder != null ? new File(parentFolder, "StoneAttack/data/leaderboard.db") : null,
                parentFolder != null ? new File(parentFolder, "StoneAttack/leaderboard.db") : null,
                parentFolder != null ? new File(parentFolder, "Leaderboard/leaderboard.db") : null,
                new File("leaderboard.db"),
                new File(plugin.getDataFolder(), "data/ztone.db"),
                new File(plugin.getDataFolder(), "ztone.db")
        };

        for (File candidate : candidates) {
            if (candidate != null && candidate.exists() && candidate.length() > 0) {
                if (!targetFile.exists() || targetFile.length() == 0) {
                    try {
                        if (targetFile.getParentFile() != null) {
                            targetFile.getParentFile().mkdirs();
                        }
                        Files.copy(candidate.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        File wal = new File(candidate.getAbsolutePath() + "-wal");
                        if (wal.exists()) {
                            Files.copy(wal.toPath(), new File(targetFile.getAbsolutePath() + "-wal").toPath(), StandardCopyOption.REPLACE_EXISTING);
                        }
                        File shm = new File(candidate.getAbsolutePath() + "-shm");
                        if (shm.exists()) {
                            Files.copy(shm.toPath(), new File(targetFile.getAbsolutePath() + "-shm").toPath(), StandardCopyOption.REPLACE_EXISTING);
                        }
                        plugin.getLogger().info("Bestehende Leaderboard-Datenbank von '" + candidate.getAbsolutePath() + "' geladen.");
                        break;
                    } catch (Exception e) {
                        plugin.getLogger().warning("Konnte Leaderboard-Datenbank von '" + candidate.getAbsolutePath() + "' nicht kopieren: " + e.getMessage());
                    }
                }
            }
        }

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setPoolName("Ztone-Leaderboard-Pool");
        hikariConfig.setDriverClassName("org.sqlite.JDBC");
        hikariConfig.setJdbcUrl("jdbc:sqlite:" + targetFile.getAbsolutePath());
        hikariConfig.setMaximumPoolSize(2);
        hikariConfig.setConnectionTimeout(15000);
        hikariConfig.setMaxLifetime(0);
        hikariConfig.setConnectionInitSql("PRAGMA foreign_keys = ON;");

        this.ownDataSource = new HikariDataSource(hikariConfig);
        try (Connection conn = ownDataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = WAL;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        } catch (SQLException ignored) {}

        initSchema();
        plugin.getLogger().info("Leaderboard-Datenbank erfolgreich geoeffnet: " + targetFile.getName());
    }

    private void initSchema() {
        try (Connection connection = getConnection()) {
            migrateOldTables(connection);

            try (Statement statement = connection.createStatement()) {
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS stoneattack_snapshots (
                            uuid VARCHAR(36) NOT NULL,
                            last_name VARCHAR(64) NOT NULL,
                            leaderboard_type VARCHAR(32) NOT NULL,
                            period VARCHAR(16) NOT NULL,
                            base_value DOUBLE NOT NULL,
                            period_start BIGINT NOT NULL,
                            PRIMARY KEY (uuid, leaderboard_type, period)
                        )
                        """);

                statement.execute("""
                        CREATE TABLE IF NOT EXISTS stoneattack_exclusions (
                            uuid VARCHAR(36) NOT NULL,
                            leaderboard_type VARCHAR(32) NOT NULL,
                            PRIMARY KEY (uuid, leaderboard_type)
                        )
                        """);

                statement.execute("""
                        CREATE TABLE IF NOT EXISTS stoneattack_period_state (
                            period VARCHAR(32) PRIMARY KEY,
                            period_start BIGINT NOT NULL
                        )
                        """);

                statement.execute("""
                        CREATE TABLE IF NOT EXISTS stoneattack_players (
                            uuid VARCHAR(36) PRIMARY KEY,
                            last_name VARCHAR(64) NOT NULL
                        )
                        """);

                statement.execute("""
                        CREATE TABLE IF NOT EXISTS stoneattack_meta (
                            meta_key VARCHAR(64) PRIMARY KEY,
                            meta_value VARCHAR(255) NOT NULL
                        )
                        """);

                statement.execute("""
                        CREATE TABLE IF NOT EXISTS stoneattack_cached_values (
                            uuid VARCHAR(36) NOT NULL,
                            leaderboard_type VARCHAR(32) NOT NULL,
                            period VARCHAR(16) NOT NULL,
                            cached_value DOUBLE NOT NULL,
                            period_start BIGINT NOT NULL,
                            PRIMARY KEY (uuid, leaderboard_type, period)
                        )
                        """);

                try {
                    statement.executeUpdate("DROP VIEW IF EXISTS snapshots;");
                    statement.executeUpdate("DROP VIEW IF EXISTS exclusions;");
                    statement.executeUpdate("DROP VIEW IF EXISTS period_state;");
                } catch (SQLException ignored) {}
            }

        } catch (SQLException e) {
            plugin.getLogger().severe("Konnte Datenbankschema fuer StoneAttack nicht anlegen: " + e.getMessage());
        }
    }

    private void migrateOldTables(Connection conn) {
        migrateTable(conn, "snapshots", "stoneattack_snapshots");
        migrateTable(conn, "exclusions", "stoneattack_exclusions");
        migrateTable(conn, "period_state", "stoneattack_period_state");
    }

    private void migrateTable(Connection conn, String oldTable, String newTable) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            boolean oldExists = false;
            boolean newExists = false;
            try (ResultSet rs = meta.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    if (oldTable.equalsIgnoreCase(name)) oldExists = true;
                    if (newTable.equalsIgnoreCase(name)) newExists = true;
                }
            }
            if (oldExists && !newExists) {
                try (Statement st = conn.createStatement()) {
                    st.execute("ALTER TABLE " + oldTable + " RENAME TO " + newTable);
                    plugin.getLogger().info("StoneAttack-Datenbank: Tabelle '" + oldTable + "' erfolgreich zu '" + newTable + "' migriert.");
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Hinweis bei StoneAttack-Tabellen-Migration von '" + oldTable + "' zu '" + newTable + "': " + e.getMessage());
        }
    }

    public Connection getConnection() throws SQLException {
        if (ownDataSource != null) {
            return ownDataSource.getConnection();
        }
        if (plugin.getPlugin().getDatabaseManager() != null && plugin.getPlugin().getDatabaseManager().getDataSource() != null) {
            return plugin.getPlugin().getDatabaseManager().getConnection();
        }
        throw new SQLException("Keine DataSource fuer StoneAttack verfuegbar!");
    }

    public void close() {
        if (ownDataSource != null && !ownDataSource.isClosed()) {
            if (plugin.getPlugin().getDatabaseManager() == null ||
                    ownDataSource != plugin.getPlugin().getDatabaseManager().getDataSource()) {
                ownDataSource.close();
            }
        }
    }
}
