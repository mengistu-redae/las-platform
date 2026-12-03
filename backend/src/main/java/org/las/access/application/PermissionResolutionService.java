package org.las.access.application;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.las.access.domain.AssignmentStatus;
import org.las.access.infrastructure.AssignmentRepository;
import org.las.access.infrastructure.RolePermissionRepository;
import org.springframework.stereotype.Service;

/**
 * Turns a signed-in user's active assignments into permissions (Section 4's description of the
 * {@code access} module). Used by {@code @RequiresPermission}.
 */
@Service
public class PermissionResolutionService {

  private final AssignmentRepository assignments;
  private final RoleExpansionService roleExpansion;
  private final RolePermissionRepository rolePermissions;

  public PermissionResolutionService(
      AssignmentRepository assignments,
      RoleExpansionService roleExpansion,
      RolePermissionRepository rolePermissions) {
    this.assignments = assignments;
    this.roleExpansion = roleExpansion;
    this.rolePermissions = rolePermissions;
  }

  public boolean hasPermission(String userId, String object, String action) {
    if (userId == null) {
      return false;
    }
    Set<String> roleCodes =
        assignments.findByUserIdAndStatus(userId, AssignmentStatus.ACTIVE).stream()
            .flatMap(a -> roleExpansion.roleCodesOf(a).stream())
            .collect(Collectors.toSet());
    if (roleCodes.isEmpty()) {
      return false;
    }
    return !rolePermissions.findMatching(List.copyOf(roleCodes), object, action).isEmpty();
  }
}
