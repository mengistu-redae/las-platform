package org.las.access.application;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.las.access.api.AssignmentActivated;
import org.las.access.api.MakerCheckerViolationException;
import org.las.access.api.SodConflictException;
import org.las.access.api.SodConflictFlagged;
import org.las.access.domain.Assignment;
import org.las.access.domain.AssignmentStatus;
import org.las.access.domain.Role;
import org.las.access.domain.SodRule;
import org.las.access.infrastructure.AssignmentRepository;
import org.las.access.infrastructure.RoleRepository;
import org.las.access.infrastructure.SodRuleRepository;
import org.las.audit.api.AuditRecorder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The request→approve→grant access lifecycle (Section 8.5 of docs/system-design.md): three
 * different people, enforced here, not just by office procedure.
 */
@Service
public class AssignmentService {

  private static final java.util.Set<String> MFA_REQUIRED_ROLE_TYPES =
      java.util.Set.of("CHECKER", "SPECIAL", "ADMIN");

  private final AssignmentRepository assignments;
  private final RoleRepository roles;
  private final SodRuleRepository sodRules;
  private final RoleExpansionService roleExpansion;
  private final KeycloakUserProvisioning keycloak;
  private final AuditRecorder auditRecorder;
  private final ApplicationEventPublisher events;

  public AssignmentService(
      AssignmentRepository assignments,
      RoleRepository roles,
      SodRuleRepository sodRules,
      RoleExpansionService roleExpansion,
      KeycloakUserProvisioning keycloak,
      AuditRecorder auditRecorder,
      ApplicationEventPublisher events) {
    this.assignments = assignments;
    this.roles = roles;
    this.sodRules = sodRules;
    this.roleExpansion = roleExpansion;
    this.keycloak = keycloak;
    this.auditRecorder = auditRecorder;
    this.events = events;
  }

  @Transactional
  public Assignment request(
      String employeeId,
      String bundleCode,
      String roleCode,
      String scopeType,
      List<String> scopeValues,
      LocalDate validFrom,
      LocalDate validTo,
      String requestedBy) {
    Assignment assignment =
        new Assignment(
            employeeId,
            bundleCode,
            roleCode,
            scopeType,
            scopeValues,
            validFrom,
            validTo,
            requestedBy);
    assignments.save(assignment);

    auditRecorder.record(
        new AccessAuditEvent(
            requestedBy,
            "ASSIGNMENT_REQUESTED",
            "SYSTEM:APPROVE_REJECT",
            "ASSIGNMENT",
            assignment.id().toString(),
            null,
            bundleCode != null ? bundleCode : roleCode,
            null,
            null));
    return assignment;
  }

  @Transactional
  public Assignment approve(UUID assignmentId, String approvedBy, String controlAcknowledgedBy) {
    Assignment assignment =
        assignments
            .findById(assignmentId)
            .orElseThrow(() -> new IllegalArgumentException("Unknown assignment"));

    List<String> candidateRoles = roleExpansion.roleCodesOf(assignment);
    List<String> existingRoles =
        assignments
            .findByEmployeeIdAndStatus(assignment.employeeId(), AssignmentStatus.ACTIVE)
            .stream()
            .flatMap(a -> roleExpansion.roleCodesOf(a).stream())
            .toList();

    checkSegregationOfDuties(assignment, candidateRoles, existingRoles, controlAcknowledgedBy);

    try {
      assignment.approve(approvedBy, controlAcknowledgedBy);
    } catch (IllegalStateException e) {
      throw new MakerCheckerViolationException(e.getMessage());
    }

    auditRecorder.record(
        new AccessAuditEvent(
            approvedBy,
            "ASSIGNMENT_APPROVED",
            "SYSTEM:APPROVE_REJECT",
            "ASSIGNMENT",
            assignment.id().toString(),
            null,
            null,
            null,
            null));
    return assignment;
  }

  @Transactional
  public Assignment grant(UUID assignmentId, String grantedBy, String username) {
    Assignment assignment =
        assignments
            .findById(assignmentId)
            .orElseThrow(() -> new IllegalArgumentException("Unknown assignment"));

    String userId;
    try {
      userId = keycloak.ensureUserEnabled(username);
      assignment.grant(grantedBy, userId);
    } catch (IllegalStateException e) {
      throw new MakerCheckerViolationException(e.getMessage());
    }

    refreshMfaRequirement(assignment.userId(), assignment.employeeId());

    auditRecorder.record(
        new AccessAuditEvent(
            grantedBy,
            "ASSIGNMENT_GRANTED",
            "SYSTEM:CONFIGURE",
            "ASSIGNMENT",
            assignment.id().toString(),
            null,
            assignment.userId(),
            null,
            null));
    events.publishEvent(
        new AssignmentActivated(assignment.id(), assignment.userId(), assignment.employeeId()));
    return assignment;
  }

  /** Nightly job: expire assignments past their end date (AC-10). */
  @Transactional
  public void expireDueAssignments(LocalDate today) {
    for (Assignment assignment :
        assignments.findByStatusAndValidToBefore(AssignmentStatus.ACTIVE, today)) {
      assignment.expire();
      refreshMfaRequirement(assignment.userId(), assignment.employeeId());
      auditRecorder.record(
          new AccessAuditEvent(
              "system",
              "ASSIGNMENT_EXPIRED",
              null,
              "ASSIGNMENT",
              assignment.id().toString(),
              null,
              null,
              "valid_to reached",
              null));
      events.publishEvent(
          new org.las.access.api.AssignmentExpired(
              assignment.id(), assignment.userId(), assignment.employeeId()));
    }
  }

  private void checkSegregationOfDuties(
      Assignment assignment,
      List<String> candidateRoles,
      List<String> existingRoles,
      String controlAcknowledgedBy) {
    if (existingRoles.isEmpty() || candidateRoles.isEmpty()) {
      return;
    }
    List<Role> allRoles = roles.findAllById(concat(candidateRoles, existingRoles));
    java.util.Map<String, Role> byCode = new java.util.HashMap<>();
    allRoles.forEach(r -> byCode.put(r.code(), r));

    for (SodRule rule : sodRules.findAll()) {
      for (String candidate : candidateRoles) {
        Role candidateRole = byCode.get(candidate);
        if (candidateRole == null) continue;
        for (String existing : existingRoles) {
          Role existingRole = byCode.get(existing);
          if (existingRole == null) continue;

          boolean forwardMatch =
              SodPatternMatcher.matches(rule.roleAPattern(), candidateRole)
                  && SodPatternMatcher.matches(rule.roleBPattern(), existingRole);
          boolean reverseMatch =
              SodPatternMatcher.matches(rule.roleAPattern(), existingRole)
                  && SodPatternMatcher.matches(rule.roleBPattern(), candidateRole);

          if (forwardMatch || reverseMatch) {
            if (rule.isProhibited()) {
              throw new SodConflictException(
                  "Prohibited pair (Annex B rule %d): %s".formatted(rule.id(), rule.risk()));
            }
            events.publishEvent(
                new SodConflictFlagged(assignment.id(), rule.id(), rule.controlCode()));
          }
        }
      }
    }
  }

  private void refreshMfaRequirement(String userId, String employeeId) {
    if (userId == null) {
      return;
    }
    boolean requiresMfa =
        assignments.findByUserIdAndStatus(userId, AssignmentStatus.ACTIVE).stream()
            .flatMap(a -> roleExpansion.roleCodesOf(a).stream())
            .map(roles::findById)
            .flatMap(java.util.Optional::stream)
            .anyMatch(r -> MFA_REQUIRED_ROLE_TYPES.contains(r.roleType()));
    keycloak.setRequiresMfa(userId, requiresMfa);
  }

  private static List<String> concat(List<String> a, List<String> b) {
    List<String> result = new java.util.ArrayList<>(a);
    result.addAll(b);
    return result;
  }
}
