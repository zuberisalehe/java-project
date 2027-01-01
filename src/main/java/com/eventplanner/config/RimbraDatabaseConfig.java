package com.eventplanner.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;
import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

/** Builds a JDBC data source from Rimbra's mysql:// DATABASE_URL in production. */
@Configuration
@Profile("prod")
public class RimbraDatabaseConfig {

    /**
     * A first V1 attempt can leave MySQL-compatible DDL behind even though Flyway
     * records the migration as failed. Repair only that initial migration so its
     * idempotent DDL can finish; leave failures in every later migration visible.
     */
    @Bean
    FlywayMigrationStrategy initialMigrationRecovery() {
        return flyway -> {
            boolean failedInitialMigration = Arrays.stream(flyway.info().all())
                    .filter(MigrationInfo::isVersioned)
                    .anyMatch(migration -> migration.getVersion().getVersion().equals("1")
                            && "init".equalsIgnoreCase(migration.getDescription())
                            && migration.getState() == MigrationState.FAILED);
            if (failedInitialMigration) {
                flyway.repair();
            }
            flyway.migrate();
        };
    }

    @Bean
    DataSource dataSource(Environment environment) {
        String configuredJdbcUrl = environment.getProperty("DB_URL");
        if (configuredJdbcUrl != null && !configuredJdbcUrl.isBlank()) {
            HikariDataSource dataSource = new HikariDataSource();
            dataSource.setJdbcUrl(configuredJdbcUrl);
            dataSource.setUsername(environment.getProperty("DB_USER", ""));
            dataSource.setPassword(environment.getProperty("DB_PASSWORD", ""));
            return dataSource;
        }

        String connectionUrl = environment.getRequiredProperty("DATABASE_URL");
        URI uri = URI.create(connectionUrl);
        if (!"mysql".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalStateException("DATABASE_URL must use the mysql:// scheme");
        }

        String[] credentials = URLDecoder.decode(uri.getRawUserInfo(), StandardCharsets.UTF_8).split(":", 2);
        if (credentials.length != 2 || uri.getHost() == null || uri.getPath() == null) {
            throw new IllegalStateException("DATABASE_URL is missing MySQL connection details");
        }

        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:mysql://" + uri.getHost() + ":" + uri.getPort() + uri.getPath()
                + "?sslMode=REQUIRED&serverTimezone=Africa/Dar_es_Salaam&allowPublicKeyRetrieval=true");
        dataSource.setUsername(credentials[0]);
        dataSource.setPassword(credentials[1]);
        dataSource.setPoolName("eventplanner-rimbra-mysql");
        return dataSource;
    }
}

