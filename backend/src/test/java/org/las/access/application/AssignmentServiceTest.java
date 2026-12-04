package org.las.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.las.access.api.AssignmentExpired;
import org.las.access.api.MakerCheckerViolationException;
import org.las.access.api.SodConflictException;
import org.las.access.api.SodConflictFlagged;
import org.las.access.domain.Assignment;
import org.las.access.domain.AssignmentStatus;
import org.las.access.domain.Role;
import org.las.access.domain.SodRule;
import org.las.access.infrastructure.AssignmentRepository;
import org.las.access.infrastructure.BundleRepository;
import org.las.access.infrastructure.RoleRepository;
import org.las.access.infrastructure.SodRuleRepository;
import org.las.audit.api.AuditRecorder;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Covers M2's ACs: a prohibited SoD pair is refused, a conditional pair is flagged, an expired
 * assignment stops working, and granting a Checker/Special/Admin role requires MFA — using the real
 * Annex B v1.0 role types and SoD rules (Section 8.1 of docs/system-design.md).
 */
class AssignmentServiceTest {

  private AssignmentRepository assignments;
  private RoleRepository roles;
  private SodRuleRepository sodRules;
  private KeycloakUserProvisioning keycloak;
  private AuditRecorder auditRecorder;
  private ApplicationEventPublisher events;
  private AssignmentService service;

  private final Role transferUser = new Role("REG_Transfer_User", "Registry", "MAKER");
  private final Role transferApprover = new Role("REG_Transfer_Approver", "Registry", "CHECKER");
  private final Role intakeUser = new Role("FO_Intake_User", "Front Office", "MAKER");

  @BeforeEach
  void setUp() {
    assignments = mock(AssignmentRepository.class);
    roles = mock(RoleRepository.class);
    sodRules = mock(SodRuleRepository.class);
    keycloak = mock(KeycloakUserProvisioning.class);
    auditRecorder = mock(AuditRecorder.class);
    events = mock(ApplicationEventPublisher.class);
    RoleExpansionService roleExpansion = new RoleExpansionService(mock(BundleRepository.class));

    service =
        new AssignmentService(
            assignments, roles, sodRules, roleExpansion, keycloak, auditRecorder, events);

    when(assignments.save(any())).thenAnswer(inv -> inv.getArgument(0));
  }

  @Test
  void approvingAProhibitedPairIsRefused() {
    Assignment existing =
        new Assignment(
            "E1", null, "REG_Transfer_User", "KEBELE", null, LocalDate.now(), null, "mgr1");
    Assignment candidate =
        new Assignment(
            "E1", null, "REG_Transfer_Approver", "CITY", null, LocalDate.now(), null, "mgr1");

    when(assignments.findById(candidate.id())).thenReturn(Optional.of(candidate));
    when(assignments.findByEmployeeIdAndStatus("E1", AssignmentStatus.ACTIVE))
        .thenReturn(List.of(existing));
    when(roles.findAllById(any())).thenReturn(List.of(transferUser, transferApprover));
    when(sodRules.findAll())
        .thenReturn(
            List.of(
                new SodRule(
                    2,
                    "REG_Transfer_User",
                    "REG_Transfer_Approver",
                    "PROHIBITED",
                    null,
                    "One person could prepare and approve a transfer of holding")));

    assertThatThrownBy(() -> service.approve(candidate.id(), "approver1", null))
        .isInstanceOf(SodConflictException.class);
  }

  @Test
  void approvingAConditionalPairIsAllowedButFlagged() {
    Assignment existing =
        new Assignment("E2", null, "FO_Intake_User", "OFFICE", null, LocalDate.now(), null, "mgr1");
    Assignment candidate =
        new Assignment(
            "E2", null, "REG_Transfer_Approver", "CITY", null, LocalDate.now(), null, "mgr1");

    when(assignments.findById(candidate.id())).thenReturn(Optional.of(candidate));
    when(assignments.findByEmployeeIdAndStatus("E2", AssignmentStatus.ACTIVE))
        .thenReturn(List.of(existing));
    when(roles.findAllById(any())).thenReturn(List.of(intakeUser, transferApprover));
    SodRule conditionalRule =
        new SodRule(
            29,
            "FO_Intake_User",
            "REG_%_Approver",
            "CONDITIONAL",
            "FO_APPROVAL_MONTHLY_REVIEW",
            "The person who meets the applicant would also decide the case");
    when(sodRules.findAll()).thenReturn(List.of(conditionalRule));

    Assignment approved = service.approve(candidate.id(), "approver1", "approver1");

    assertThat(approved.approvedBy()).isEqualTo("approver1");
    verify(events)
        .publishEvent(new SodConflictFlagged(candidate.id(), 29, "FO_APPROVAL_MONTHLY_REVIEW"));
  }

  @Test
  void approvalBySameUserWhoRequestedIsRejected() {
    Assignment candidate =
        new Assignment(
            "E3", null, "CAD_Map_Viewer", "CITY", null, LocalDate.now(), null, "same-user");
    when(assignments.findById(candidate.id())).thenReturn(Optional.of(candidate));
    when(assignments.findByEmployeeIdAndStatus(any(), any())).thenReturn(List.of());

    assertThatThrownBy(() -> service.approve(candidate.id(), "same-user", null))
        .isInstanceOf(MakerCheckerViolationException.class);
  }

  @Test
  void grantingACheckerRoleRequiresMfa() {
    Assignment candidate =
        new Assignment(
            "E4", null, "REG_Transfer_Approver", "CITY", null, LocalDate.now(), null, "mgr1");
    when(assignments.findById(candidate.id())).thenReturn(Optional.of(candidate));
    when(keycloak.ensureUserEnabled("jdoe")).thenReturn("kc-user-id-1");
    when(assignments.findByUserIdAndStatus("kc-user-id-1", AssignmentStatus.ACTIVE))
        .thenReturn(List.of(candidate));
    when(roles.findById("REG_Transfer_Approver")).thenReturn(Optional.of(transferApprover));

    service.grant(candidate.id(), "grantor1", "jdoe");

    verify(keycloak).setRequiresMfa("kc-user-id-1", true);
  }

  @Test
  void grantingAMakerOnlyRoleDoesNotRequireMfa() {
    Assignment candidate =
        new Assignment(
            "E5", null, "REG_Transfer_User", "KEBELE", null, LocalDate.now(), null, "mgr1");
    when(assignments.findById(candidate.id())).thenReturn(Optional.of(candidate));
    when(keycloak.ensureUserEnabled("jsmith")).thenReturn("kc-user-id-2");
    when(assignments.findByUserIdAndStatus("kc-user-id-2", AssignmentStatus.ACTIVE))
        .thenReturn(List.of(candidate));
    when(roles.findById("REG_Transfer_User")).thenReturn(Optional.of(transferUser));

    service.grant(candidate.id(), "grantor1", "jsmith");

    verify(keycloak).setRequiresMfa("kc-user-id-2", false);
  }

  @Test
  void expiringAChecksersLastActiveAssignmentClearsMfa() {
    Assignment expiring =
        new Assignment(
            "E6",
            null,
            "REG_Transfer_Approver",
            "CITY",
            null,
            LocalDate.now().minusYears(1),
            LocalDate.now().minusDays(1),
            "mgr1");
    when(assignments.findById(expiring.id())).thenReturn(Optional.of(expiring));
    when(keycloak.ensureUserEnabled("checker1")).thenReturn("kc-user-id-6");
    when(roles.findById("REG_Transfer_Approver")).thenReturn(Optional.of(transferApprover));
    // While still active, granting sets requires_mfa=true.
    when(assignments.findByUserIdAndStatus("kc-user-id-6", AssignmentStatus.ACTIVE))
        .thenReturn(List.of(expiring));
    service.grant(expiring.id(), "grantor1", "checker1");
    verify(keycloak).setRequiresMfa("kc-user-id-6", true);

    // Once it's the only active assignment and it expires, no active role remains.
    when(assignments.findByStatusAndValidToBefore(AssignmentStatus.ACTIVE, LocalDate.now()))
        .thenReturn(List.of(expiring));
    when(assignments.findByUserIdAndStatus("kc-user-id-6", AssignmentStatus.ACTIVE))
        .thenReturn(List.of());

    service.expireDueAssignments(LocalDate.now());

    assertThat(expiring.status()).isEqualTo(AssignmentStatus.EXPIRED);
    verify(keycloak).setRequiresMfa("kc-user-id-6", false);
    verify(events).publishEvent(new AssignmentExpired(expiring.id(), "kc-user-id-6", "E6"));
  }
}
