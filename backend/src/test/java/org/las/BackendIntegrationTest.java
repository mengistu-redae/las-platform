package org.las;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Boots the full application against a real PostgreSQL container: every Flyway migration must apply
 * cleanly (the real risk with 5 hand-written SQL files across 4 modules), and the audit.event
 * insert-only trigger must actually reject UPDATE/DELETE (Section 8.3's AC — this can't be verified
 * any other way, since the trigger lives in the database, not in Java).
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class BackendIntegrationTest {

  @Container
  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>(
          DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"));

  @DynamicPropertySource
  static void datasourceProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
  }

  @Autowired private DataSource dataSource;

  @Test
  void contextLoadsAndAllMigrationsApply() {
    // If Flyway or Hibernate validation failed, @SpringBootTest would already have failed to
    // start. Reaching this line is itself the assertion; this just adds a concrete data check.
    JdbcTemplate jdbc = new JdbcTemplate(dataSource);
    Integer roleCount = jdbc.queryForObject("select count(*) from iam.role", Integer.class);
    assertThat(roleCount).isEqualTo(59);
  }

  @Test
  void auditEventRejectsUpdateAndDelete() {
    JdbcTemplate jdbc = new JdbcTemplate(dataSource);
    jdbc.update(
        "insert into audit.event (actor_id, action, entity_type, entity_id, hash) "
            + "values ('tester', 'TEST_ACTION', 'TEST_ENTITY', '1', 'deadbeef')");

    assertThatThrownBy(
            () -> jdbc.update("update audit.event set action = 'TAMPERED' where entity_id = '1'"))
        .hasMessageContaining("insert-only");

    assertThatThrownBy(() -> jdbc.update("delete from audit.event where entity_id = '1'"))
        .hasMessageContaining("insert-only");
  }
}
