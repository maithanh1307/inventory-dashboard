package com.vehicle.inventory.migration;

import com.vehicle.inventory.support.AbstractIntegrationTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class FlywayMigrationIT extends AbstractIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migrationsCreateAllTables() {
        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()",
                String.class);

        assertThat(tables).contains("dealership", "vehicle", "aging_action");
    }

    @Test
    void seedCreatesTwoDealerships() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM dealership", Integer.class);

        assertThat(count).isGreaterThanOrEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 89, 90, 91, 400})
    void seedContainsBoundaryAges(int ageInDays) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM vehicle WHERE status <> 'SOLD' AND DATEDIFF(CURDATE(), stock_in_date) = ?",
                Integer.class, ageInDays);

        assertThat(count).isGreaterThan(0);
    }

    @Test
    void seedContainsActionHistory() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM aging_action", Integer.class);

        assertThat(count).isGreaterThan(0);
    }
}
