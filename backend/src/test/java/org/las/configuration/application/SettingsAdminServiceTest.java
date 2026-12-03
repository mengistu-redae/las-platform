package org.las.configuration.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.las.audit.api.AuditRecorder;
import org.las.configuration.domain.SettingDefinition;
import org.las.configuration.domain.SettingStatus;
import org.las.configuration.domain.SettingValue;
import org.las.configuration.infrastructure.SettingDefinitionRepository;
import org.las.configuration.infrastructure.SettingSchemaValidator;
import org.las.configuration.infrastructure.SettingValidationException;
import org.las.configuration.infrastructure.SettingValueRepository;
import org.springframework.context.ApplicationEventPublisher;

/** Covers M2's AC: "A setting change takes effect only after a different admin confirms it." */
class SettingsAdminServiceTest {

  private SettingDefinitionRepository definitions;
  private SettingValueRepository values;
  private AuditRecorder auditRecorder;
  private ApplicationEventPublisher events;
  private SettingsAdminService service;

  @BeforeEach
  void setUp() {
    definitions = mock(SettingDefinitionRepository.class);
    values = mock(SettingValueRepository.class);
    auditRecorder = mock(AuditRecorder.class);
    events = mock(ApplicationEventPublisher.class);
    service =
        new SettingsAdminService(
            definitions, values, new SettingSchemaValidator(), auditRecorder, events);

    SettingDefinition definition =
        new SettingDefinition(
            "notice.period.days",
            "INT",
            "{\"type\": \"integer\", \"minimum\": 1, \"maximum\": 90}",
            "GLOBAL",
            "LEGAL",
            true,
            "15",
            "en",
            "ti");
    when(definitions.findById("notice.period.days")).thenReturn(Optional.of(definition));
    when(values.findByKeyAndStatus(any(), any())).thenReturn(java.util.List.of());
    when(values.findByKeyAndScopeTypeAndScopeIdAndStatus(any(), any(), any(), any()))
        .thenReturn(Optional.empty());
  }

  @Test
  void proposeRejectsALegalSettingWithNoLegalReference() {
    assertThatThrownBy(
            () ->
                service.propose(
                    "notice.period.days", "GLOBAL", null, "20", null, "admin1", "updating period"))
        .isInstanceOf(SettingValidationException.class);
  }

  @Test
  void proposeRejectsAValueThatFailsTheSchema() {
    assertThatThrownBy(
            () ->
                service.propose(
                    "notice.period.days",
                    "GLOBAL",
                    null,
                    "999",
                    "Proclamation X",
                    "admin1",
                    "reason"))
        .isInstanceOf(SettingValidationException.class);
  }

  @Test
  void confirmByTheSameUserWhoProposedIsRejected() {
    SettingValue proposed =
        service.propose(
            "notice.period.days", "GLOBAL", null, "20", "Proclamation X", "admin1", "reason");
    when(values.findById(proposed.id())).thenReturn(Optional.of(proposed));

    assertThatThrownBy(() -> service.confirm(proposed.id(), "admin1"))
        .isInstanceOf(SelfConfirmationException.class);
    assertThat(proposed.status()).isEqualTo(SettingStatus.PENDING_CONFIRMATION);
  }

  @Test
  void confirmByADifferentUserActivatesTheSetting() {
    SettingValue proposed =
        service.propose(
            "notice.period.days", "GLOBAL", null, "20", "Proclamation X", "admin1", "reason");
    when(values.findById(proposed.id())).thenReturn(Optional.of(proposed));

    SettingValue confirmed = service.confirm(proposed.id(), "admin2");

    assertThat(confirmed.status()).isEqualTo(SettingStatus.ACTIVE);
    assertThat(confirmed.confirmedBy()).isEqualTo("admin2");
  }
}
