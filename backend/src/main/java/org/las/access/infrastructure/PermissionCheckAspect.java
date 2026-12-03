package org.las.access.infrastructure;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.las.access.api.RequiresPermission;
import org.las.access.application.PermissionResolutionService;
import org.las.shared.api.CurrentUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class PermissionCheckAspect {

  private final PermissionResolutionService permissions;

  public PermissionCheckAspect(PermissionResolutionService permissions) {
    this.permissions = permissions;
  }

  @Before("@annotation(requiresPermission)")
  public void checkPermission(RequiresPermission requiresPermission) {
    if (!permissions.hasPermission(
        CurrentUser.id(), requiresPermission.object(), requiresPermission.action())) {
      throw new AccessDeniedException(
          "Missing permission %s/%s"
              .formatted(requiresPermission.object(), requiresPermission.action()));
    }
  }
}
