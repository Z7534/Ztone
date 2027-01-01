package de.Z7534.ztone.claims.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import de.Z7534.ztone.clansystem.managers.DatabaseManager;
import de.Z7534.ztone.clansystem.storage.StorageType;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class Database {

    private final Logger logger;
    private final File dataFolder;
    private final DatabaseManager dbManager;
    private final String dbFileName;
    private final boolean autoMigrateLegacyDb;
    private HikariDataSource ownDataSource;

    private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Claims-DB-Writer");
        t.setDaemon(true);
        return t;
    });

    @FunctionalInterface
    public interface SqlWork {
        void run(Connection connection) throws SQLException;
    }

    public Database(Logger logger, DatabaseManager dbManager) {
        this(logger, null, dbManager, "claims.db");
    }

    public Database(Logger logger, File dataFolder, DatabaseManager dbManager, String dbFileName) {
        this(logger, dataFolder, dbManager, dbFileName, false);
    }

    public Database(Logger logger, File dataFolder, DatabaseManager dbManager, String dbFileName, boolean autoMigrateLegacyDb) {
        this.logger = logger;
        this.dataFolder = dataFolder;
        this.dbManager = dbManager;
        this.dbFileName = (dbFileName != null && !dbFileName.isBlank()) ? dbFileName : "claims.db";
        this.autoMigrateLegacyDb = autoMigrateLegacyDb;
    }

    public boolean isMariaDb() {
        return dbManager != null && dbManager.getDialect() != null && dbManager.getDialect().type() == StorageType.MARIADB;
    }

    public synchronized void connect() {
        try {
            if (isMariaDb()) {
                if (dbManager.getDataSource() == null) {
                    logger.severe("Zentraler DatabaseManager ist nicht bereit fuer Claims (MariaDB)!");
                    return;
                }
                createTables();
                return;
            }

            File folder = (dataFolder != null) ? dataFolder : (dbManager != null ? dbManager.getPlugin().getDataFolder() : new File("."));
            File targetFile = new File(folder, dbFileName);

            if (autoMigrateLegacyDb && (!targetFile.exists() || targetFile.length() == 0)) {
                File parentFolder = folder.getParentFile();
                File[] candidates = new File[] {
                        new File(folder, "claims.db"),
                        new File(folder, "data/claims.db"),
                        parentFolder != null ? new File(parentFolder, "Claims/claims.db") : null,
                        parentFolder != null ? new File(parentFolder, "Claims/data/claims.db") : null,
                        parentFolder != null ? new File(parentFolder, "claims/claims.db") : null,
                        parentFolder != null ? new File(parentFolder, "claims/data/claims.db") : null,
                        new File("claims.db"),
                        new File(folder, "data/ztone.db"),
                        new File(folder, "ztone.db")
                };

                for (File candidate : candidates) {
                    if (candidate != null && candidate.exists() && candidate.length() > 0) {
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
                            logger.info("Bestehende Claims-Datenbank von '" + candidate.getAbsolutePath() + "' geladen.");
                            break;
                        } catch (Exception e) {
                            logger.warning("Konnte Claims-Datenbank von '" + candidate.getAbsolutePath() + "' nicht kopieren: " + e.getMessage());
                        }
                    }
                }
            }

            if (targetFile.getParentFile() != null && !targetFile.getParentFile().exists()) {
                targetFile.getParentFile().mkdirs();
            }

            HikariConfig hikariConfig = new HikariConfig();
            hikariConfig.setPoolName("Ztone-Claims-Pool");
            hikariConfig.setDriverClassName("org.sqlite.JDBC");
            hikariConfig.setJdbcUrl("jdbc:sqlite:" + targetFile.getAbsolutePath());
            hikariConfig.setMaximumPoolSize(5);
            hikariConfig.setConnectionTimeout(15000);
            hikariConfig.setMaxLifetime(0);
            // PRAGMA busy_timeout & foreign_keys auf JEDER Pool-Connection setzen (verhindert SQLITE_BUSY bei Backups)
            hikariConfig.setConnectionInitSql("PRAGMA foreign_keys = ON; PRAGMA busy_timeout = 10000;");

            this.ownDataSource = new HikariDataSource(hikariConfig);
            try (Connection conn = ownDataSource.getConnection(); Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA journal_mode = WAL;");
                stmt.execute("PRAGMA synchronous = NORMAL;");
            }

            createTables();
            logger.info("Claims-Datenbank erfolgreich geoeffnet: " + targetFile.getName());

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Konnte Claims-Tabellen in der Datenbank nicht anlegen", e);
        }
    }

    private void migrateOldTables(Connection conn) {
        migrateTable(conn, "players", "claims_players");
        migrateTable(conn, "claims", "claims_claims");
        migrateTable(conn, "claim_chunks", "claims_chunks");
        migrateTable(conn, "claim_trust", "claims_trust");
        migrateTable(conn, "claim_managers", "claims_managers");
        migrateTable(conn, "claim_bans", "claims_bans");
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
                    logger.info("Claims-Datenbank: Tabelle '" + oldTable + "' erfolgreich zu '" + newTable + "' migriert.");
                }
            }
        } catch (Exception e) {
            logger.warning("Hinweis bei Claims-Tabellen-Migration von '" + oldTable + "' zu '" + newTable + "': " + e.getMessage());
        }
    }

    private void createTables() throws SQLException {
        boolean maria = isMariaDb();
        String uuidType = maria ? "VARCHAR(36)" : "TEXT";
        String autoInc = maria ? "INT AUTO_INCREMENT PRIMARY KEY" : "INTEGER PRIMARY KEY AUTOINCREMENT";

        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            migrateOldTables(conn);

            st.execute("CREATE TABLE IF NOT EXISTS claims_players (" +
                    "uuid " + uuidType + " PRIMARY KEY," +
                    "name VARCHAR(64) NOT NULL," +
                    "bonus_claim_slots INTEGER NOT NULL DEFAULT 0," +
                    "playtime_seconds BIGINT NOT NULL DEFAULT 0," +
                    "board_line_enabled INTEGER NOT NULL DEFAULT 1," +
                    "fence_line_enabled INTEGER NOT NULL DEFAULT 1," +
                    "entry_hint_enabled INTEGER NOT NULL DEFAULT 1," +
                    "explosions_enabled INTEGER NOT NULL DEFAULT 0," +
                    "claim_map_enabled INTEGER NOT NULL DEFAULT 1," +
                    "inactivity_exempt INTEGER NOT NULL DEFAULT 0," +
                    "last_seen BIGINT NOT NULL DEFAULT 0" +
                    ");");

            try {
                st.execute("ALTER TABLE claims_players ADD COLUMN explosions_enabled INTEGER NOT NULL DEFAULT 0;");
            } catch (SQLException ignored) {
            }
            try {
                st.execute("ALTER TABLE claims_players ADD COLUMN claim_map_enabled INTEGER NOT NULL DEFAULT 1;");
            } catch (SQLException ignored) {
            }
            try {
                st.execute("ALTER TABLE claims_players ADD COLUMN inactivity_exempt INTEGER NOT NULL DEFAULT 0;");
            } catch (SQLException ignored) {
            }

            int allMask = de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK;
            st.execute("CREATE TABLE IF NOT EXISTS claims_claims (" +
                    "id " + autoInc + "," +
                    "owner_uuid " + uuidType + " NOT NULL," +
                    "name VARCHAR(128) NOT NULL," +
                    "world VARCHAR(128) NOT NULL," +
                    "visitor_perm_mask INTEGER NOT NULL DEFAULT 0," +
                    "clan_trust_enabled INTEGER NOT NULL DEFAULT 0," +
                    "clan_perm_mask INTEGER NOT NULL DEFAULT " + allMask + "," +
                    "ally_trust_enabled INTEGER NOT NULL DEFAULT 0," +
                    "ally_perm_mask INTEGER NOT NULL DEFAULT " + allMask + "," +
                    "ban_all INTEGER NOT NULL DEFAULT 0," +
                    "created_at BIGINT NOT NULL" +
                    ");");

            try {
                st.execute("ALTER TABLE claims_claims ADD COLUMN clan_trust_enabled INTEGER NOT NULL DEFAULT 0;");
            } catch (SQLException ignored) {
            }
            try {
                st.execute("ALTER TABLE claims_claims ADD COLUMN clan_perm_mask INTEGER NOT NULL DEFAULT " + allMask + ";");
            } catch (SQLException ignored) {
            }
            try {
                st.execute("ALTER TABLE claims_claims ADD COLUMN ally_trust_enabled INTEGER NOT NULL DEFAULT 0;");
            } catch (SQLException ignored) {
            }
            try {
                st.execute("ALTER TABLE claims_claims ADD COLUMN ally_perm_mask INTEGER NOT NULL DEFAULT " + allMask + ";");
            } catch (SQLException ignored) {
            }
            try {
                st.execute("ALTER TABLE claims_claims ADD COLUMN ban_all INTEGER NOT NULL DEFAULT 0;");
            } catch (SQLException ignored) {
            }

            st.execute("CREATE TABLE IF NOT EXISTS claims_chunks (" +
                    "claim_id INTEGER NOT NULL REFERENCES claims_claims(id) ON DELETE CASCADE," +
                    "chunk_x INTEGER NOT NULL," +
                    "chunk_z INTEGER NOT NULL," +
                    "PRIMARY KEY (claim_id, chunk_x, chunk_z)" +
                    ");");

            st.execute("CREATE TABLE IF NOT EXISTS claims_trust (" +
                    "claim_id INTEGER NOT NULL REFERENCES claims_claims(id) ON DELETE CASCADE," +
                    "player_uuid " + uuidType + " NOT NULL," +
                    "perm_mask INTEGER NOT NULL DEFAULT 0," +
                    "PRIMARY KEY (claim_id, player_uuid)" +
                    ");");

            st.execute("CREATE TABLE IF NOT EXISTS claims_managers (" +
                    "claim_id INTEGER NOT NULL REFERENCES claims_claims(id) ON DELETE CASCADE," +
                    "player_uuid " + uuidType + " NOT NULL," +
                    "PRIMARY KEY (claim_id, player_uuid)" +
                    ");");

            st.execute("CREATE TABLE IF NOT EXISTS claims_bans (" +
                    "claim_id INTEGER NOT NULL REFERENCES claims_claims(id) ON DELETE CASCADE," +
                    "player_uuid " + uuidType + " NOT NULL," +
                    "PRIMARY KEY (claim_id, player_uuid)" +
                    ");");

            try {
                st.execute("CREATE INDEX IF NOT EXISTS idx_claims_chunks_world ON claims_chunks(claim_id);");
                st.execute("CREATE INDEX IF NOT EXISTS idx_claims_owner ON claims_claims(owner_uuid);");
            } catch (SQLException ignored) {
            }

            st.execute("CREATE TABLE IF NOT EXISTS claims_logs (" +
                    "id " + autoInc + "," +
                    "claim_id INTEGER," +
                    "claim_name TEXT," +
                    "world TEXT NOT NULL," +
                    "player_uuid TEXT NOT NULL," +
                    "player_name TEXT NOT NULL," +
                    "action TEXT NOT NULL," +
                    "timestamp BIGINT NOT NULL," +
                    "details TEXT" +
                    ");");

            st.execute("CREATE TABLE IF NOT EXISTS claims_log_chunks (" +
                    "log_id INTEGER NOT NULL," +
                    "chunk_x INTEGER NOT NULL," +
                    "chunk_z INTEGER NOT NULL," +
                    "PRIMARY KEY (log_id, chunk_x, chunk_z)" +
                    ");");

            try {
                st.execute("CREATE INDEX IF NOT EXISTS idx_claims_logs_claim_id ON claims_logs(claim_id);");
                st.execute("CREATE INDEX IF NOT EXISTS idx_claims_logs_timestamp ON claims_logs(timestamp);");
                st.execute("CREATE INDEX IF NOT EXISTS idx_claims_log_chunks_pos ON claims_log_chunks(chunk_x, chunk_z);");
            } catch (SQLException ignored) {
            }

            try {
                st.executeUpdate("DROP VIEW IF EXISTS players;");
                st.executeUpdate("DROP VIEW IF EXISTS claims;");
                st.executeUpdate("DROP VIEW IF EXISTS claim_chunks;");
                st.executeUpdate("DROP VIEW IF EXISTS claim_trust;");
                st.executeUpdate("DROP VIEW IF EXISTS claim_managers;");
                st.executeUpdate("DROP VIEW IF EXISTS claim_bans;");
            } catch (SQLException ignored) {
            }
        }
    }

    public synchronized boolean isConnected() {
        if (ownDataSource != null) {
            return !ownDataSource.isClosed();
        }
        return dbManager != null && dbManager.getDataSource() != null && !dbManager.getDataSource().isClosed();
    }

    public Connection getConnection() throws SQLException {
        if (ownDataSource != null) {
            return ownDataSource.getConnection();
        }
        if (dbManager != null) {
            return dbManager.getConnection();
        }
        throw new SQLException("Keine Datenbankverbindung fuer Claims verfuegbar!");
    }

    public void runAsync(Runnable task) {
        try {
            writer.execute(() -> {
                try {
                    task.run();
                } catch (Throwable t) {
                    logger.log(Level.SEVERE, "Fehler bei einer asynchronen Datenbank-Aufgabe", t);
                }
            });
        } catch (RejectedExecutionException ex) {
            logger.warning("Datenbank-Aufgabe verworfen, da die Datenbank bereits geschlossen wird.");
        }
    }

    public synchronized void inTransaction(SqlWork work) throws SQLException {
        try (Connection c = getConnection()) {
            boolean previous = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                work.run(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException rollbackError) {
                    logger.warning("Rollback fehlgeschlagen: " + rollbackError.getMessage());
                }
                throw e;
            } finally {
                try {
                    c.setAutoCommit(previous);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public void close() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(15, TimeUnit.SECONDS)) {
                logger.warning("Nicht alle Datenbank-Schreibzugriffe wurden rechtzeitig fertig.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (ownDataSource != null && !ownDataSource.isClosed()) {
            ownDataSource.close();
        }
    }
}
