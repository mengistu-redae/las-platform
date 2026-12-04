package org.las.cadastre.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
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
 * Covers M4's spatial acceptance criteria against a real PostGIS instance (Section 13's testing
 * strategy: "Spatial | Testcontainers PostGIS with fixture parcels | Overlap, split and merge
 * topology") — the GeoJSON↔storage-SRID conversion and the overlap/area predicates only run
 * correctly against real PostgreSQL/PostGIS functions, not mocks.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class ParcelServiceTest {

  @Container
  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>(
          DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"));

  @DynamicPropertySource
  static void datasourceProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add(
        "las.jurisdiction.profile-path",
        () -> {
          try {
            return java.nio.file.Paths.get(
                    ParcelServiceTest.class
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
  private static JdbcTemplate jdbc;

  @BeforeAll
  static void setUpUsers(@Autowired DataSource dataSource) {
    jdbc = new JdbcTemplate(dataSource);
    grantCadastreRole("city-surveyor", "CITY", "NULL");
    grantCadastreRole("kebele01-surveyor", "KEBELE", "ARRAY['01']");
  }

  private static void grantCadastreRole(String userId, String scopeType, String scopeValuesSql) {
    jdbc.update(
        """
        INSERT INTO iam.assignment
          (id, user_id, employee_id, role_code, scope_type, scope_values, valid_from, status,
           requested_by, approved_by, granted_by, next_review_at)
        VALUES
          (gen_random_uuid(), ?, ?, 'CAD_Survey_User', ?, %s, CURRENT_DATE, 'ACTIVE',
           'test-requester', 'test-approver', 'test-granter', CURRENT_DATE + INTERVAL '6 months')
        """
            .formatted(scopeValuesSql),
        userId,
        "EMP-" + userId,
        scopeType);
  }

  /** Bypasses {@link ParcelService#get}'s current-only filter to check a RETIRED row's status. */
  private static String lifecycleStatusOf(UUID id) {
    return jdbc.queryForObject(
        "select lifecycle_status from cadastre.spatial_unit where id = ?", String.class, id);
  }

  private static String rectangle(double minLon, double minLat, double maxLon, double maxLat) {
    return """
        {"type":"Polygon","coordinates":[[[%f,%f],[%f,%f],[%f,%f],[%f,%f],[%f,%f]]]}
        """
        .formatted(minLon, minLat, maxLon, minLat, maxLon, maxLat, minLon, maxLat, minLon, minLat);
  }

  @Test
  void registeringAnOverlappingParcelIsRejected() {
    parcelService.register(
        "01",
        rectangle(38.00, 13.00, 38.002, 13.002),
        "TOTAL_STATION",
        "RESIDENTIAL",
        null,
        null,
        null,
        LocalDate.now(),
        "city-surveyor");

    assertThatThrownBy(
            () ->
                parcelService.register(
                    "01",
                    rectangle(38.001, 13.00, 38.003, 13.002),
                    "TOTAL_STATION",
                    "RESIDENTIAL",
                    null,
                    null,
                    null,
                    LocalDate.now(),
                    "city-surveyor"))
        .isInstanceOf(ParcelOverlapException.class);
  }

  @Test
  void registeringANonOverlappingParcelSucceeds() {
    SpatialUnit unit =
        parcelService.register(
            "01",
            rectangle(39.00, 13.00, 39.002, 13.002),
            "TOTAL_STATION",
            "RESIDENTIAL",
            null,
            null,
            null,
            LocalDate.now(),
            "city-surveyor");

    assertThat(unit.lifecycleStatus()).isEqualTo("REGISTERED");
    assertThat(unit.localParcelNo()).isNotBlank();
    assertThat(unit.areaM2()).isNotNull().isGreaterThan(java.math.BigDecimal.ZERO);
  }

  @Test
  void subdivisionRetiresParentAndCreatesChildrenWithLineageAndAreaCheck() {
    SpatialUnit parent =
        parcelService.register(
            "01",
            rectangle(40.00, 13.00, 40.004, 13.004),
            "GNSS_SURVEY",
            "RESIDENTIAL",
            null,
            null,
            null,
            LocalDate.now(),
            "city-surveyor");
    UUID transactionId = UUID.randomUUID();

    List<SpatialUnit> children =
        parcelService.subdivide(
            parent.id(),
            List.of(
                new ChildParcelInput(
                    "01",
                    rectangle(40.00, 13.00, 40.002, 13.004),
                    "GNSS_SURVEY",
                    "RESIDENTIAL",
                    null,
                    null,
                    null,
                    LocalDate.now()),
                new ChildParcelInput(
                    "01",
                    rectangle(40.002, 13.00, 40.004, 13.004),
                    "GNSS_SURVEY",
                    "RESIDENTIAL",
                    null,
                    null,
                    null,
                    LocalDate.now())),
            transactionId,
            "city-surveyor");

    assertThat(children).hasSize(2);
    assertThat(children).allSatisfy(c -> assertThat(c.lifecycleStatus()).isEqualTo("REGISTERED"));
    assertThat(children.get(0).id()).isNotEqualTo(parent.id());
    assertThat(children.get(1).id()).isNotEqualTo(parent.id());

    assertThat(lifecycleStatusOf(parent.id())).isEqualTo("RETIRED");

    List<org.las.cadastre.domain.ParcelLineage> lineage =
        parcelService.lineage(parent.id(), "descendants");
    assertThat(lineage).hasSize(2);
    assertThat(lineage).allSatisfy(l -> assertThat(l.transactionId()).isEqualTo(transactionId));
    assertThat(lineage)
        .extracting(org.las.cadastre.domain.ParcelLineage::lineageType)
        .containsOnly("SUBDIVISION");
  }

  @Test
  void subdivisionWithMismatchedAreaIsRejected() {
    SpatialUnit parent =
        parcelService.register(
            "01",
            rectangle(41.00, 13.00, 41.004, 13.004),
            "LEGACY_DIGITISED",
            "RESIDENTIAL",
            null,
            null,
            null,
            LocalDate.now(),
            "city-surveyor");

    assertThatThrownBy(
            () ->
                parcelService.subdivide(
                    parent.id(),
                    List.of(
                        new ChildParcelInput(
                            "01",
                            rectangle(41.00, 13.00, 41.0015, 13.004),
                            "LEGACY_DIGITISED",
                            "RESIDENTIAL",
                            null,
                            null,
                            null,
                            LocalDate.now()),
                        new ChildParcelInput(
                            "01",
                            rectangle(41.0025, 13.00, 41.004, 13.004),
                            "LEGACY_DIGITISED",
                            "RESIDENTIAL",
                            null,
                            null,
                            null,
                            LocalDate.now())),
                    UUID.randomUUID(),
                    "city-surveyor"))
        .isInstanceOf(ParcelAreaMismatchException.class);
  }

  @Test
  void consolidationRetiresParentsAndCreatesChildWithLineage() {
    SpatialUnit parentA =
        parcelService.register(
            "01",
            rectangle(42.00, 13.00, 42.002, 13.002),
            "GNSS_SURVEY",
            "RESIDENTIAL",
            null,
            null,
            null,
            LocalDate.now(),
            "city-surveyor");
    SpatialUnit parentB =
        parcelService.register(
            "01",
            rectangle(42.002, 13.00, 42.004, 13.002),
            "GNSS_SURVEY",
            "RESIDENTIAL",
            null,
            null,
            null,
            LocalDate.now(),
            "city-surveyor");
    UUID transactionId = UUID.randomUUID();

    SpatialUnit merged =
        parcelService.consolidate(
            List.of(parentA.id(), parentB.id()),
            new ChildParcelInput(
                "01",
                rectangle(42.00, 13.00, 42.004, 13.002),
                "GNSS_SURVEY",
                "RESIDENTIAL",
                null,
                null,
                null,
                LocalDate.now()),
            transactionId,
            "city-surveyor");

    assertThat(merged.lifecycleStatus()).isEqualTo("REGISTERED");
    assertThat(lifecycleStatusOf(parentA.id())).isEqualTo("RETIRED");
    assertThat(lifecycleStatusOf(parentB.id())).isEqualTo("RETIRED");

    List<org.las.cadastre.domain.ParcelLineage> lineage =
        parcelService.lineage(merged.id(), "ancestors");
    assertThat(lineage).hasSize(2);
    assertThat(lineage)
        .extracting(org.las.cadastre.domain.ParcelLineage::lineageType)
        .containsOnly("CONSOLIDATION");
  }

  @Test
  void dossierShowsThePreviousBoundary() {
    SpatialUnit parent =
        parcelService.register(
            "01",
            rectangle(43.00, 13.00, 43.004, 13.004),
            "GNSS_SURVEY",
            "RESIDENTIAL",
            null,
            null,
            null,
            LocalDate.now(),
            "city-surveyor");
    List<SpatialUnit> children =
        parcelService.subdivide(
            parent.id(),
            List.of(
                new ChildParcelInput(
                    "01",
                    rectangle(43.00, 13.00, 43.002, 13.004),
                    "GNSS_SURVEY",
                    "RESIDENTIAL",
                    null,
                    null,
                    null,
                    LocalDate.now()),
                new ChildParcelInput(
                    "01",
                    rectangle(43.002, 13.00, 43.004, 13.004),
                    "GNSS_SURVEY",
                    "RESIDENTIAL",
                    null,
                    null,
                    null,
                    LocalDate.now())),
            UUID.randomUUID(),
            "city-surveyor");

    ParcelDossier dossier = parcelService.dossier(children.get(0).id(), "city-surveyor");

    assertThat(dossier.current().id()).isEqualTo(children.get(0).id());
    assertThat(dossier.previousBoundaries())
        .extracting(SpatialUnit::id)
        .containsExactly(parent.id());
    assertThat(dossier.previousBoundaries().get(0).lifecycleStatus()).isEqualTo("RETIRED");
  }

  @Test
  void aKebeleRestrictedMakerCannotRegisterOutsideTheirKebele() {
    assertThatThrownBy(
            () ->
                parcelService.register(
                    "99",
                    rectangle(44.00, 13.00, 44.002, 13.002),
                    "GNSS_SURVEY",
                    "RESIDENTIAL",
                    null,
                    null,
                    null,
                    LocalDate.now(),
                    "kebele01-surveyor"))
        .isInstanceOf(ParcelOutOfScopeException.class);
  }

  @Test
  void aKebeleRestrictedMakerCanRegisterInsideTheirKebele() {
    SpatialUnit unit =
        parcelService.register(
            "01",
            rectangle(45.00, 13.00, 45.002, 13.002),
            "GNSS_SURVEY",
            "RESIDENTIAL",
            null,
            null,
            null,
            LocalDate.now(),
            "kebele01-surveyor");

    assertThat(unit.kebeleCode()).isEqualTo("01");

    // search is scope-filtered too: a different kebele is invisible to this maker.
    assertThat(parcelService.search(null, "99", null, "kebele01-surveyor")).isEmpty();
    assertThat(parcelService.search(null, "01", null, "kebele01-surveyor"))
        .extracting(SpatialUnit::id)
        .contains(unit.id());
  }
}
