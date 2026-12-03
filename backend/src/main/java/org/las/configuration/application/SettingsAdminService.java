package org.las.configuration.application;

import java.util.UUID;
import org.las.audit.api.AuditRecorder;
import org.las.configuration.api.SettingActivated;
import org.las.configuration.domain.SettingDefinition;
import org.las.configuration.domain.SettingStatus;
import org.las.configuration.domain.SettingValue;
import org.las.configuration.infrastructure.SettingDefinitionRepository;
import org.las.configuration.infrastructure.SettingSchemaValidator;
import org.las.configuration.infrastructure.SettingValidationException;
import org.las.configuration.infrastructure.SettingValueRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proposes and confirms setting values under the two-person rule (Section 4.1 of
 * docs/system-design.md): one admin proposes, a different admin confirms before it takes effect.
 */
@Service
public class SettingsAdminService {

  private final SettingDefinitionRepository definitions;
  private final SettingValueRepository values;
  private final SettingSchemaValidator validator;
  private final AuditRecorder auditRecorder;
  private final ApplicationEventPublisher events;

  public SettingsAdminService(
      SettingDefinitionRepository definitions,
      SettingValueRepository values,
      SettingSchemaValidator validator,
      AuditRecorder auditRecorder,
      ApplicationEventPublisher events) {
    this.definitions = definitions;
    this.values = values;
    this.validator = validator;
    this.auditRecorder = auditRecorder;
    this.events = events;
  }

  @Transactional
  public SettingValue propose(
      String key,
      String scopeType,
      String scopeId,
      String valueJson,
      String legalReference,
      String proposedBy,
      String reason) {
    SettingDefinition definition =
        definitions
            .findById(key)
            .orElseThrow(() -> new SettingValidationException("Unknown setting: " + key));

    if (definition.legalReferenceRequired()
        && (legalReference == null || legalReference.isBlank())) {
      throw new SettingValidationException(
          "Setting " + key + " is LEGAL and requires a legal reference");
    }
    validator.validate(definition.jsonSchema(), valueJson);

    int nextVersion =
        values.findByKeyAndStatus(key, SettingStatus.ACTIVE).stream()
                .mapToInt(SettingValue::version)
                .max()
                .orElse(0)
            + 1;

    SettingValue proposed =
        new SettingValue(
            key, scopeType, scopeId, valueJson, legalReference, proposedBy, reason, nextVersion);
    values.save(proposed);

    auditRecorder.record(
        new ConfigurationAuditEvent(
            proposedBy,
            "SETTING_PROPOSED",
            "SYSTEM:CONFIGURE",
            "SETTING_VALUE",
            proposed.id().toString(),
            null,
            valueJson,
            reason,
            null));
    return proposed;
  }

  @Transactional
  public SettingValue confirm(UUID settingValueId, String confirmedBy) {
    SettingValue candidate =
        values
            .findById(settingValueId)
            .orElseThrow(() -> new SettingValidationException("Unknown setting value"));

    if (confirmedBy.equals(candidate.proposedBy())) {
      throw new SelfConfirmationException(
          "The confirming admin must differ from the proposing admin");
    }

    values
        .findByKeyAndScopeTypeAndScopeIdAndStatus(
            candidate.key(), candidate.scopeType(), candidate.scopeId(), SettingStatus.ACTIVE)
        .ifPresent(SettingValue::supersede);

    candidate.confirm(confirmedBy);

    auditRecorder.record(
        new ConfigurationAuditEvent(
            confirmedBy,
            "SETTING_CONFIRMED",
            "SYSTEM:CONFIGURE",
            "SETTING_VALUE",
            candidate.id().toString(),
            null,
            candidate.value(),
            null,
            null));
    events.publishEvent(
        new SettingActivated(candidate.key(), candidate.scopeType(), candidate.scopeId()));
    return candidate;
  }
}
