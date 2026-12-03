package org.las.access.application;

import java.util.regex.Pattern;
import org.las.access.domain.Role;

/**
 * Matches a {@code iam.sod_rule} role pattern against a role: an exact code, a SQL-LIKE-style
 * {@code %} wildcard on the code, {@code TYPE:<RoleType>} for every role of that type, or {@code
 * MODULE_NOT:<Module>} for every role outside that Annex B module (see the comment in {@code
 * V5__seed_annex_b_v1_0.sql} for why — some Annex B rules apply to a role type or to "every role
 * except System", not to a nameable set of codes).
 */
public final class SodPatternMatcher {

  private SodPatternMatcher() {}

  public static boolean matches(String pattern, Role role) {
    if (pattern.startsWith("TYPE:")) {
      return role.roleType().equalsIgnoreCase(pattern.substring("TYPE:".length()));
    }
    if (pattern.startsWith("MODULE_NOT:")) {
      return !role.module().equalsIgnoreCase(pattern.substring("MODULE_NOT:".length()));
    }
    if (pattern.contains("%")) {
      String regex = Pattern.quote(pattern).replace("%", "\\E.*\\Q");
      return role.code().matches(regex);
    }
    return pattern.equals(role.code());
  }
}
