package org.las.access.api;

import java.util.Optional;
import java.util.Set;

/**
 * The shared scope filter (Section 8.1 of docs/system-design.md): "A shared scope filter adds the
 * user's kebeles... to every repository query, and every command re-checks the target parcel's
 * kebele before it runs." Kebele-only for now; batch and consent scopes belong to later roles.
 */
public interface ScopeResolver {

  /**
   * The kebele codes the user is restricted to for this permission, among their active assignments
   * that grant it. Empty {@link Optional} means unrestricted (the user holds at least one matching
   * assignment whose scope is not KEBELE, e.g. CITY). A present but empty set means the user holds
   * no matching KEBELE-scoped grant with any kebele actually assigned, i.e. no access.
   */
  Optional<Set<String>> kebeleScopeFor(String userId, String object, String action);
}
