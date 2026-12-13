package com.rpindustries.chemtrack;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@Tag("integration")
@Testcontainers
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_TESTCONTAINERS", matches = "true")
class TestcontainersMySqlIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("chem_track_it")
            .withUsername("testuser")
            .withPassword("testpass");

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry reg) {
        reg.add("spring.datasource.url", mysql::getJdbcUrl);
        reg.add("spring.datasource.username", mysql::getUsername);
        reg.add("spring.datasource.password", mysql::getPassword);
        reg.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        reg.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        reg.add("spring.flyway.locations", () -> "classpath:db/migration/common,classpath:db/migration/mysql");
        reg.add("chemtrack.jwt.secret", () -> "IntegrationTestJwtSecretKeyWithSufficientEntropyForHS256!");
        reg.add("chemtrack.admin.username", () -> "it_admin");
        reg.add("chemtrack.admin.password", () -> "Integration#2026");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void mysqlFlywayMigrationsAndAuditTriggerEnforced() {
        Integer chemCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM chemicals", Integer.class);
        assertNotNull(chemCount);
        assertTrue(chemCount >= 5);

        assertThrows(Exception.class, () ->
                jdbcTemplate.execute("UPDATE audit_logs SET details = 'tampered' WHERE id = 1"));
    }
}
