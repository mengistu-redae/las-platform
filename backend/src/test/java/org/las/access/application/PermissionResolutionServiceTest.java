package org.las.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.las.access.domain.Assignment;
import org.las.access.domain.AssignmentStatus;
import org.las.access.domain.RolePermission;
import org.las.access.infrastructure.AssignmentRepository;
import org.las.access.infrastructure.RolePermissionRepository;

/**
 * Covers the shared kebele-scope filter (Section 8.1 of docs/system-design.md): "A shared scope
 * filter adds the user's kebeles... to every repository query."
 */
class PermissionResolutionServiceTest {

  private AssignmentRepository assignments;
  private RolePermissionRepository rolePermissions;
  private PermissionResolutionService service;

  @BeforeEach
  void setUp() {
    assignments = mock(AssignmentRepository.class);
    rolePermissions = mock(RolePermissionRepository.class);
    service =
        new PermissionResolutionService(
            assignments, new PassThroughRoleExpansion(), rolePermissions);
  }

  @Test
  void aKebeleScopedAssignmentRestrictsToItsKebeles() {
    Assignment assignment =
        new Assignment(
            "E1",
            null,
            "CAD_Survey_User",
            "KEBELE",
            List.of("03", "04"),
            LocalDate.now(),
            null,
            "mgr1");
    assignment.grant("granter1", "surveyor-1");
    when(assignments.findByUserIdAndStatus("surveyor-1", AssignmentStatus.ACTIVE))
        .thenReturn(List.of(assignment));
    when(rolePermissions.findMatching(any(), any(), any()))
        .thenReturn(List.of(mock(RolePermission.class)));

    assertThat(service.kebeleScopeFor("surveyor-1", "CADASTRE_SURVEY", "CREATE_EDIT"))
        .contains(Set.of("03", "04"));
  }

  @Test
  void aCityScopedAssignmentIsUnrestricted() {
    Assignment assignment =
        new Assignment(
            "E2", null, "CAD_Survey_Approver", "CITY", null, LocalDate.now(), null, "mgr1");
    assignment.grant("granter1", "approver-1");
    when(assignments.findByUserIdAndStatus("approver-1", AssignmentStatus.ACTIVE))
        .thenReturn(List.of(assignment));
    when(rolePermissions.findMatching(any(), any(), any()))
        .thenReturn(List.of(mock(RolePermission.class)));

    assertThat(service.kebeleScopeFor("approver-1", "CADASTRE_SURVEY", "APPROVE_REJECT")).isEmpty();
  }

  @Test
  void noMatchingAssignmentMeansNoAccess() {
    when(assignments.findByUserIdAndStatus("stranger", AssignmentStatus.ACTIVE))
        .thenReturn(List.of());

    assertThat(service.kebeleScopeFor("stranger", "CADASTRE_SURVEY", "CREATE_EDIT"))
        .contains(Set.of());
  }

  /** Avoids depending on BundleRepository: every assignment here is a direct role, not a bundle. */
  private static final class PassThroughRoleExpansion extends RoleExpansionService {
    PassThroughRoleExpansion() {
      super(null);
    }

    @Override
    public List<String> roleCodesOf(Assignment assignment) {
      return assignment.roleCode() != null ? List.of(assignment.roleCode()) : List.of();
    }
  }
}
