package org.milk13.joint.server.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.sql.DataSource;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteConfig;

/**
 * SQLite database in {@code <data-dir>/joint.db}. Flyway (auto-configured by Spring Boot)
 * creates and updates the schema from {@code src/main/resources/db/migration} on startup.
 */
@Configuration
public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);
    private static final DateTimeFormatter BACKUP_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Bean
    public DataSource dataSource(JointProperties properties) throws IOException {
        Path dataDir = properties.dataDir().toAbsolutePath();
        // SQLite creates the database file, but not the directory it is in.
        Files.createDirectories(dataDir);
        Path databaseFile = dataDir.resolve("joint.db");
        log.info("Using SQLite database {}", databaseFile);

        SQLiteConfig sqlite = new SQLiteConfig();
        // Write-ahead logging: readers do not block the writer and the writer does not block readers.
        sqlite.setJournalMode(SQLiteConfig.JournalMode.WAL);
        // SQLite ignores FOREIGN KEY constraints unless they are switched on for each connection.
        sqlite.enforceForeignKeys(true);
        // When another connection holds the write lock, wait up to 5 s instead of failing at once.
        sqlite.setBusyTimeout(5_000);
        // A transaction takes the write lock when it begins (BEGIN IMMEDIATE), not at its first
        // write. So "check, then insert" inside a transaction cannot be overtaken by another
        // writer, and a transaction never fails because it started reading before another
        // one wrote (SQLite does not wait in that case, it reports "database is locked").
        sqlite.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);

        HikariConfig pool = new HikariConfig();
        pool.setPoolName("joint-sqlite");
        pool.setJdbcUrl("jdbc:sqlite:" + databaseFile);
        // The settings above are applied to every connection the pool opens.
        pool.setDataSourceProperties(sqlite.toProperties());
        // SQLite allows only one writer at a time, so a large pool would not help.
        pool.setMaximumPoolSize(4);
        return new HikariDataSource(pool);
    }

    /**
     * Before a newer server version changes the schema of an existing database, a copy of the
     * database is saved in {@code <data-dir>/backups}: an update must never be the reason for
     * lost messages. A new, empty database needs no copy.
     */
    @Bean
    public FlywayMigrationStrategy backupBeforeMigration(DataSource dataSource, JointProperties properties) {
        return flyway -> {
            MigrationInfoService info = flyway.info();
            MigrationInfo current = info.current();
            if (current != null && info.pending().length > 0) {
                Path backup = properties.dataDir().toAbsolutePath().resolve("backups").resolve(
                        "joint-schema-v" + current.getVersion() + "-" + LocalDateTime.now().format(BACKUP_TIME) + ".db");
                try {
                    Files.createDirectories(backup.getParent());
                    try (Connection connection = dataSource.getConnection();
                         Statement statement = connection.createStatement()) {
                        // A consistent copy, including what is still in the write-ahead log.
                        statement.execute("VACUUM INTO '" + backup.toString().replace("'", "''") + "'");
                    }
                } catch (IOException | SQLException e) {
                    throw new IllegalStateException("Could not save a copy of the database to " + backup
                            + " before updating its schema; the database was not changed", e);
                }
                log.info("Database schema is at version {}, updating it. Copy of the database before the update: {}",
                        current.getVersion(), backup);
            }
            flyway.migrate();
        };
    }
}
