package org.las.access.application;

/**
 * Port to the identity provider's admin API (Section 8.5: "SYS_User_Admin creates or enables the
 * Keycloak account and activates the approved assignment"). Implemented against Keycloak's Admin
 * REST API in {@code infrastructure}; faked in tests.
 */
public interface KeycloakUserProvisioning {

  /** Ensures a (possibly already-existing) user is enabled and returns their Keycloak user id. */
  String ensureUserEnabled(String username);

  /**
   * Sets or clears the {@code requires_mfa} attribute that the realm's conditional-OTP browser flow
   * reads (AC-12: Checker/Special/Admin roles need two-factor sign-in).
   *
   * @param userId the Keycloak user id (as returned by {@link #ensureUserEnabled}, and as stored in
   *     {@code iam.assignment.user_id}) — not the username.
   */
  void setRequiresMfa(String userId, boolean required);
}
