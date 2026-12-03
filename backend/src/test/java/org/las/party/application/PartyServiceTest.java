package org.las.party.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.las.audit.api.AuditRecorder;
import org.las.party.domain.Party;
import org.las.party.infrastructure.GroupMemberRepository;
import org.las.party.infrastructure.PartyRepository;
import org.las.shared.api.VersioningHelper;

/** Covers M3's AC: "API ... create and find parties", and Section 5.3's append-only versioning. */
class PartyServiceTest {

  private PartyRepository parties;
  private PartyService service;

  @BeforeEach
  void setUp() {
    parties = mock(PartyRepository.class);
    GroupMemberRepository groupMembers = mock(GroupMemberRepository.class);
    AuditRecorder auditRecorder = mock(AuditRecorder.class);
    service =
        new PartyService(
            parties, groupMembers, new VersioningHelper<>(), auditRecorder, new ObjectMapper());

    when(parties.save(any())).thenAnswer(inv -> inv.getArgument(0));
  }

  @Test
  void createsAPartyWithVersionOne() {
    Party party =
        service.create(
            "NATURAL_PERSON", "Abebe Kebede", "ID-001", "0911000000", null, null, "admin1");

    assertThat(party.name()).isEqualTo("Abebe Kebede");
    assertThat(party.version()).isEqualTo(1);
    assertThat(party.validTo()).isNull();
  }

  @Test
  void updateClosesTheCurrentVersionAndCreatesANewOne() {
    Party original =
        new Party("NATURAL_PERSON", "Abebe Kebede", "ID-001", "0911000000", null, null, "admin1");
    when(parties.findByIdAndValidToIsNull(original.id())).thenReturn(Optional.of(original));

    Party updated =
        service.update(
            original.id(), "Abebe K. Tesfaye", "ID-001", "0911000001", null, null, "admin2");

    assertThat(original.validTo()).isNotNull();
    assertThat(updated.version()).isEqualTo(2);
    assertThat(updated.name()).isEqualTo("Abebe K. Tesfaye");
    assertThat(updated.id()).isNotEqualTo(original.id());
  }

  @Test
  void searchDelegatesToRepository() {
    Party party = new Party("NATURAL_PERSON", "Tsehay", "ID-002", null, null, null, "admin1");
    when(parties.search("Tsehay")).thenReturn(List.of(party));

    assertThat(service.search("Tsehay")).containsExactly(party);
  }
}
