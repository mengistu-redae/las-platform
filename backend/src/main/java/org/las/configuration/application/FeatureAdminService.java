package org.las.configuration.application;

import java.util.Set;
import java.util.UUID;
import org.las.audit.api.AuditRecorder;
import org.las.configuration.api.FeatureToggled;
import org.las.configuration.domain.Feature;
import org.las.configuration.domain.SettingStatus;
import org.las.configuration.infrastructure.FeatureRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proposes and confirms module/service/integration switches under the two-person rule (Section
 * 4.1). Core modules can never be disabled.
 */
@Service
public class FeatureAdminService {

  private static final Set<String> CORE_MODULES =
      Set.of(
          "module.party",
          "module.cadastre",
          "module.registry",
          "module.transactions",
          "module.documents",
          "module.audit",
          "module.references",
          "module.configuration",
          "module.access");

  private final FeatureRepository features;
  private final AuditRecorder auditRecorder;
  private final ApplicationEventPublisher events;

  public FeatureAdminService(
      FeatureRepository features, AuditRecorder auditRecorder, ApplicationEventPublisher events) {
    this.features = features;
    this.auditRecorder = auditRecorder;
    this.events = events;
  }

  @Transactional
  public Feature propose(
      String key,
      boolean enabled,
      String scopeType,
      String scopeId,
      String proposedBy,
      String reason) {
    if (!enabled && CORE_MODULES.contains(key)) {
      throw new CoreModuleException(key);
    }

    Feature proposed = new Feature(key, enabled, scopeType, scopeId, proposedBy, reason);
    features.save(proposed);

    auditRecorder.record(
        new ConfigurationAuditEvent(
            proposedBy,
            "FEATURE_PROPOSED",
            "SYSTEM:CONFIGURE",
            "FEATURE",
            proposed.id().toString(),
            null,
            String.valueOf(enabled),
            reason,
            null));
    return proposed;
  }

  @Transactional
  public Feature confirm(UUID featureId, String confirmedBy) {
    Feature candidate =
        features.findById(featureId).orElseThrow(() -> new CoreModuleException("unknown feature"));

    if (confirmedBy.equals(candidate.proposedBy())) {
      throw new SelfConfirmationException(
          "The confirming admin must differ from the proposing admin");
    }

    features
        .findByKeyAndScopeTypeAndScopeIdAndStatus(
            candidate.key(), candidate.scopeType(), candidate.scopeId(), SettingStatus.ACTIVE)
        .ifPresent(Feature::supersede);

    candidate.confirm(confirmedBy);

    auditRecorder.record(
        new ConfigurationAuditEvent(
            confirmedBy,
            "FEATURE_CONFIRMED",
            "SYSTEM:CONFIGURE",
            "FEATURE",
            candidate.id().toString(),
            null,
            String.valueOf(candidate.enabled()),
            null,
            null));
    events.publishEvent(
        new FeatureToggled(
            candidate.key(), candidate.scopeType(), candidate.scopeId(), candidate.enabled()));
    return candidate;
  }
}
