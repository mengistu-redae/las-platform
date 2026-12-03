package org.las.shared.api;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** The signed-in user's Keycloak subject id, read from the current request's JWT. */
public final class CurrentUser {

  private CurrentUser() {}

  public static String id() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
      return null;
    }
    return jwt.getSubject();
  }
}
