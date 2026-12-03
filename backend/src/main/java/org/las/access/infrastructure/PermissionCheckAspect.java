package org.las.access.infrastructure;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.las.access.api.RequiresPermission;
import org.las.access.application.PermissionResolutionService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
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
    String userId = currentUserId();
    if (!permissions.hasPermission(
        userId, requiresPermission.object(), requiresPermission.action())) {
      throw new AccessDeniedException(
          "Missing permission %s/%s"
              .formatted(requiresPermission.object(), requiresPermission.action()));
    }
  }

  private String currentUserId() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
      return null;
    }
    return jwt.getSubject();
  }
}
