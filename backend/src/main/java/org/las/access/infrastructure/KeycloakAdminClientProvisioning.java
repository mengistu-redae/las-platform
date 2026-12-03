package org.las.access.infrastructure;

import jakarta.ws.rs.core.Response;
import java.util.List;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.UserRepresentation;
import org.las.access.application.KeycloakUserProvisioning;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class KeycloakAdminClientProvisioning implements KeycloakUserProvisioning {

  private final Keycloak keycloak;
  private final String realm;

  public KeycloakAdminClientProvisioning(
      @Value("${las.keycloak.admin.server-url}") String serverUrl,
      @Value("${las.keycloak.admin.realm}") String realm,
      @Value("${las.keycloak.admin.client-id}") String clientId,
      @Value("${las.keycloak.admin.client-secret}") String clientSecret) {
    this.realm = realm;
    this.keycloak =
        KeycloakBuilder.builder()
            .serverUrl(serverUrl)
            .realm(realm)
            .clientId(clientId)
            .clientSecret(clientSecret)
            .grantType(OAuth2Constants.CLIENT_CREDENTIALS)
            .build();
  }

  @Override
  public String ensureUserEnabled(String username) {
    UsersResource users = keycloak.realm(realm).users();
    List<UserRepresentation> found = users.search(username, true);
    if (!found.isEmpty()) {
      UserRepresentation existing = found.get(0);
      if (!Boolean.TRUE.equals(existing.isEnabled())) {
        existing.setEnabled(true);
        users.get(existing.getId()).update(existing);
      }
      return existing.getId();
    }

    UserRepresentation newUser = new UserRepresentation();
    newUser.setUsername(username);
    newUser.setEnabled(true);
    try (Response response = users.create(newUser)) {
      return org.keycloak.admin.client.CreatedResponseUtil.getCreatedId(response);
    }
  }

  @Override
  public void setRequiresMfa(String userId, boolean required) {
    UserResource user = keycloak.realm(realm).users().get(userId);
    UserRepresentation rep = user.toRepresentation();
    rep.singleAttribute("requires_mfa", String.valueOf(required));
    user.update(rep);
  }
}
