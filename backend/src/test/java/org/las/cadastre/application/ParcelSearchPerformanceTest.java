package org.las.cadastre.application;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.las.cadastre.domain.SpatialUnit;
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
 * Covers M4's AC: "parcel panel loads in under 1.5 s on 20,000 test parcels" — the real path is the
 * map-viewport (bbox) search, which is what actually exercises the GIST index on {@code geom}
 * (Section 11's performance target).
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class ParcelSearchPerformanceTest {

  @Container
  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>(
          DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"));

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add(
        "las.jurisdiction.profile-path",
        () -> {
          try {
            return java.nio.file.Paths.get(
                    ParcelSearchPerformanceTest.class
                        .getClassLoader()
                        .getResource("jurisdiction/test-jurisdiction.yaml")
                        .toURI())
                .toString();
          } catch (java.net.URISyntaxException e) {
            throw new IllegalStateException(e);
          }
        });
  }

  @Autowired private ParcelService parcelService;

  @BeforeAll
  static void seedTwentyThousandParcelsAndAGrantedUser(@Autowired DataSource dataSource) {
    JdbcTemplate jdbc = new JdbcTemplate(dataSource);

    jdbc.update(
        """
        INSERT INTO iam.assignment
          (id, user_id, employee_id, role_code, scope_type, scope_values, valid_from, status,
           requested_by, approved_by, granted_by, next_review_at)
        VALUES
          (gen_random_uuid(), 'perf-viewer', 'EMP-perf-viewer', 'CAD_Map_Viewer', 'CITY', NULL,
           CURRENT_DATE, 'ACTIVE', 'test-requester', 'test-approver', 'test-granter',
           CURRENT_DATE + INTERVAL '6 months')
        """);

    // 200 x 100 = 20,000 small, non-overlapping cells, generated server-side in one statement —
    // not 20,000 individual saves, which would dominate the measured time for no good reason.
    jdbc.update(
        """
        INSERT INTO cadastre.spatial_unit
          (id, local_parcel_no, kebele_code, geom, accuracy_class, lifecycle_status, origin,
           version, valid_from, created_by)
        SELECT
          gen_random_uuid(),
          'PERF-' || x || '-' || y,
          '99',
          ST_Multi(ST_Transform(ST_SetSRID(ST_MakeEnvelope(
            50.0 + x * 0.0002, 10.0 + y * 0.0002,
            50.0 + x * 0.0002 + 0.0001, 10.0 + y * 0.0002 + 0.0001, 4326), 4326), 20137)),
          'LEGACY_DIGITISED',
          'REGISTERED',
          'ADJUDICATION',
          1,
          now(),
          'perf-seed'
        FROM generate_series(0, 199) x, generate_series(0, 99) y
        """);
  }

  @Test
  void parcelPanelMapViewportSearchLoadsUnderOneAndAHalfSeconds() {
    // A viewport covering a 20x20 block (400 of the 20,000 parcels) — a realistic map load.
    double[] bbox = {50.0, 10.0, 50.0 + 20 * 0.0002, 10.0 + 20 * 0.0002};

    long start = System.nanoTime();
    java.util.List<SpatialUnit> results = parcelService.search(bbox, null, null, "perf-viewer");
    long elapsedMs = (System.nanoTime() - start) / 1_000_000;

    assertThat(results).hasSizeGreaterThanOrEqualTo(400);
    assertThat(elapsedMs)
        .describedAs("parcel panel / map viewport search time (ms)")
        .isLessThan(1500);
  }
}
