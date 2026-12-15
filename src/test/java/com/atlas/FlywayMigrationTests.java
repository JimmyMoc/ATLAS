package com.atlas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlywayMigrationTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void baselineMigrationIsApplied() {
        Integer applied = jdbc.queryForObject(
            "SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success = true",
            Integer.class);
        assertThat(applied).isEqualTo(1);
    }

    @Test
    void requiredExtensionsAreInstalled() {
        Integer count = jdbc.queryForObject(
            "SELECT count(*) FROM pg_extension WHERE extname IN ('ltree', 'pgcrypto')",
            Integer.class);
        assertThat(count).isEqualTo(2);
    }

    @Test
    void authenticationTablesExist() {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.tables "
                        + "WHERE table_schema = 'public' AND table_name IN ('app_user', 'refresh_token')",
                Integer.class);
        assertThat(count).isEqualTo(2);
    }
}
