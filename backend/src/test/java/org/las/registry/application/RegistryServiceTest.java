package org.las.registry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.las.party.application.PartyService;
import org.las.party.domain.Party;
import org.las.registry.domain.BaUnit;
import org.las.registry.domain.Rrr;
import org.las.registry.domain.RrrParty;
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
 * Covers M5's acceptance criteria against a real Postgres instance: the share-sum check and the
 * {@code EXCLUDE USING gist} constraints on {@code rrr_party} only mean something against the real
 * database, not mocks (Section 13's testing strategy).
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class RegistryServiceTest {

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
                    RegistryServiceTest.class
                        .getClassLoader()
                        .getResource("jurisdiction/test-jurisdiction.yaml")
                        .toURI())
                .toString();
          } catch (java.net.URISyntaxException e) {
            throw new IllegalStateException(e);
          }
        });
  }

  @Autowired private RegistryService registryService;
  @Autowired private PartyService partyService;
  private static JdbcTemplate jdbc;

  @BeforeAll
  static void setUp(@Autowired DataSource dataSource) {
    jdbc = new JdbcTemplate(dataSource);
  }

  private static UUID newParcel(String localParcelNo) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO cadastre.spatial_unit
          (id, local_parcel_no, kebele_code, geom, accuracy_class, lifecycle_status, origin,
           version, valid_from, created_by)
        VALUES (?, ?, '01', ST_Multi(ST_GeomFromText('POLYGON((0 0,1 0,1 1,0 1,0 0))', 20137)),
                'GNSS_SURVEY', 'REGISTERED', 'ADJUDICATION', 1, now(), 'test')
        """,
        id,
        localParcelNo);
    return id;
  }

  private static UUID newSource() {
    UUID documentId = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO doc.document
          (id, reference_id, original_filename, content_type, size_bytes, sha256_checksum,
           storage_bucket, storage_key, uploaded_by, uploaded_at)
        VALUES (?, ?, 'evidence.pdf', 'application/pdf', 1,
                '0000000000000000000000000000000000000000000000000000000000000000', 'test-bucket',
                'test-key', 'test', now())
        """,
        documentId,
        UUID.randomUUID());
    UUID sourceId = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO doc.source (id, source_type, document_id, description, created_by, created_at)
        VALUES (?, 'CONTRACT', ?, 'test source', 'test', now())
        """,
        sourceId,
        documentId);
    return sourceId;
  }

  private Party newNaturalPerson(String name) {
    return partyService.create("NATURAL_PERSON", name, null, null, null, null, "test");
  }

  @Test
  void registeringARightWithSharesNotSummingToOneIsRejected() {
    UUID parcelId = newParcel("REG-01");
    BaUnit holding =
        registryService.createHolding(List.of(parcelId), List.of("PRINCIPAL_PARCEL"), "tester");
    Party holder = newNaturalPerson("Solo Holder");
    UUID sourceId = newSource();

    assertThatThrownBy(
            () ->
                registryService.registerRight(
                    holding.id(),
                    "RIGHT",
                    "OLD_POSSESSION",
                    List.of(new HolderInput(holder.id(), "HOLDER", 1, 3)),
                    sourceId,
                    null,
                    null,
                    null,
                    "not applicable, single unmarried holder with a bad share",
                    "tester"))
        .isInstanceOf(ShareSumException.class);
  }

  @Test
  void oneHoldingCanCoverTwoParcels() {
    UUID parcelA = newParcel("REG-02A");
    UUID parcelB = newParcel("REG-02B");

    BaUnit holding =
        registryService.createHolding(
            List.of(parcelA, parcelB), List.of("PRINCIPAL_PARCEL", "ADDITIONAL_PARCEL"), "tester");

    HoldingDetail detail = registryService.holdingDetail(holding.id());
    assertThat(detail.spatialUnitIds()).containsExactlyInAnyOrder(parcelA, parcelB);
  }

  @Test
  void jointSpousalDefaultIsEnforced() {
    UUID parcelId = newParcel("REG-03");
    BaUnit holding =
        registryService.createHolding(List.of(parcelId), List.of("PRINCIPAL_PARCEL"), "tester");
    UUID sourceId = newSource();

    Party husband = newNaturalPerson("Husband");
    Party wife = newNaturalPerson("Wife");
    Party marriage =
        partyService.create(
            "GROUP", "Marriage of Husband and Wife", null, null, null, null, "tester");
    partyService.addMember(marriage.id(), husband.id(), "SPOUSE", null, null);
    partyService.addMember(marriage.id(), wife.id(), "SPOUSE", null, null);

    Rrr rrr =
        registryService.registerRight(
            holding.id(),
            "RIGHT",
            "OLD_POSSESSION",
            List.of(new HolderInput(husband.id(), "HOLDER", 1, 1)),
            sourceId,
            null,
            null,
            null,
            null,
            "tester");

    List<RrrParty> holders =
        registryService.holdingDetail(holding.id()).rights().stream()
            .filter(r -> r.rrr().id().equals(rrr.id()))
            .findFirst()
            .orElseThrow()
            .holders();

    assertThat(holders).hasSize(2);
    assertThat(holders)
        .extracting(RrrParty::partyId)
        .containsExactlyInAnyOrder(husband.id(), wife.id());
    assertThat(holders)
        .allSatisfy(
            h -> {
              assertThat(h.shareNum()).isEqualTo(1);
              assertThat(h.shareDen()).isEqualTo(2);
            });
  }

  @Test
  void jointSpousalDefaultIsSkippedWithOptOutReason() {
    UUID parcelId = newParcel("REG-04");
    BaUnit holding =
        registryService.createHolding(List.of(parcelId), List.of("PRINCIPAL_PARCEL"), "tester");
    UUID sourceId = newSource();

    Party husband = newNaturalPerson("Husband2");
    Party wife = newNaturalPerson("Wife2");
    Party marriage = partyService.create("GROUP", "Marriage 2", null, null, null, null, "tester");
    partyService.addMember(marriage.id(), husband.id(), "SPOUSE", null, null);
    partyService.addMember(marriage.id(), wife.id(), "SPOUSE", null, null);

    Rrr rrr =
        registryService.registerRight(
            holding.id(),
            "RIGHT",
            "OLD_POSSESSION",
            List.of(new HolderInput(husband.id(), "HOLDER", 1, 1)),
            sourceId,
            null,
            null,
            null,
            "spouse explicitly opted out, reason on file",
            "tester");

    List<RrrParty> holders =
        registryService.holdingDetail(holding.id()).rights().stream()
            .filter(r -> r.rrr().id().equals(rrr.id()))
            .findFirst()
            .orElseThrow()
            .holders();

    assertThat(holders).hasSize(1);
    assertThat(holders.get(0).partyId()).isEqualTo(husband.id());
  }

  @Test
  void partialShareTransferKeepsTheOutgoingHoldersLinkInHistoryAndHistoryShowsAllVersions() {
    UUID parcelId = newParcel("REG-05");
    BaUnit holding =
        registryService.createHolding(List.of(parcelId), List.of("PRINCIPAL_PARCEL"), "tester");
    UUID sourceId = newSource();
    Party holderA = newNaturalPerson("Holder A");
    Party holderB = newNaturalPerson("Holder B");
    Party holderC = newNaturalPerson("Holder C");

    Rrr rrr =
        registryService.registerRight(
            holding.id(),
            "RIGHT",
            "OLD_POSSESSION",
            List.of(
                new HolderInput(holderA.id(), "HOLDER", 1, 2),
                new HolderInput(holderB.id(), "CO_HOLDER", 1, 2)),
            sourceId,
            null,
            null,
            null,
            "two unrelated co-holders, not spouses",
            "tester");

    RrrParty originalA =
        registryService.holdingDetail(holding.id()).rights().get(0).holders().stream()
            .filter(h -> h.partyId().equals(holderA.id()))
            .findFirst()
            .orElseThrow();

    // Holder A sells half their share to Holder C: A keeps 1/4, B keeps 1/2, C gets 1/4.
    registryService.updateHolders(
        rrr.id(),
        List.of(
            new HolderInput(holderA.id(), "HOLDER", 1, 4),
            new HolderInput(holderB.id(), "CO_HOLDER", 1, 2),
            new HolderInput(holderC.id(), "CO_HOLDER", 1, 4)),
        sourceId,
        "partial share transfer",
        "tester");

    RegistryHistory history = registryService.history(holding.id());
    List<RrrParty> allPartiesForRrr =
        history.rrrParties().stream().filter(p -> p.rrrId().equals(rrr.id())).toList();

    // 2 original + 3 new = 5 rows total; the original A row must still be present, closed.
    assertThat(allPartiesForRrr).hasSize(5);
    RrrParty closedOriginalA =
        allPartiesForRrr.stream()
            .filter(p -> p.id().equals(originalA.id()))
            .findFirst()
            .orElseThrow();
    assertThat(closedOriginalA.validTo()).isNotNull();
    assertThat(closedOriginalA.shareNum()).isEqualTo(1);
    assertThat(closedOriginalA.shareDen()).isEqualTo(2);

    List<RrrParty> active = registryService.holdingDetail(holding.id()).rights().get(0).holders();
    assertThat(active).hasSize(3);
  }

  @Test
  void updatingHoldersToSharesNotSummingToOneIsRejected() {
    UUID parcelId = newParcel("REG-06");
    BaUnit holding =
        registryService.createHolding(List.of(parcelId), List.of("PRINCIPAL_PARCEL"), "tester");
    UUID sourceId = newSource();
    Party holder = newNaturalPerson("Holder D");

    Rrr rrr =
        registryService.registerRight(
            holding.id(),
            "RIGHT",
            "OLD_POSSESSION",
            List.of(new HolderInput(holder.id(), "HOLDER", 1, 1)),
            sourceId,
            null,
            null,
            null,
            "not applicable",
            "tester");

    assertThatThrownBy(
            () ->
                registryService.updateHolders(
                    rrr.id(),
                    List.of(new HolderInput(holder.id(), "HOLDER", 1, 3)),
                    sourceId,
                    "bad update",
                    "tester"))
        .isInstanceOf(ShareSumException.class);
  }
}
