package org.milk13.joint.server.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

        HikariConfig pool = new HikariConfig();
        pool.setPoolName("joint-sqlite");
        pool.setJdbcUrl("jdbc:sqlite:" + databaseFile);
        // The settings above are applied to every connection the pool opens.
        pool.setDataSourceProperties(sqlite.toProperties());
        // SQLite allows only one writer at a time, so a large pool would not help.
        pool.setMaximumPoolSize(4);
        return new HikariDataSource(pool);
    }
}
