package org.las.shared.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Keycloak (OIDC/OAuth2) as the resource server (Section 8.2). Authorisation itself is decided by
 * the {@code access} module's {@code @RequiresPermission}, not by this filter chain — this only
 * establishes "is there a valid token" and leaves the public endpoints open.
 *
 * <p>Inactive under the {@code test} profile: integration tests that don't exercise security itself
 * (e.g. the Flyway-migration/DB smoke test) would otherwise need a reachable Keycloak just to
 * resolve a {@link JwtDecoder} at startup. See {@code TestSecurityConfig}.
 */
@Configuration
@Profile("!test")
public class SecurityConfig {

  /**
   * Issuer and JWK-set locations are deliberately separate properties, not Spring Boot's single
   * {@code issuer-uri} auto-config: in Docker Compose, the browser authenticates against Keycloak's
   * host-published port, so tokens carry that address as {@code iss}, while this process must fetch
   * the signing keys via Keycloak's internal service address. A single {@code issuer-uri} would
   * need to be both, which isn't possible across the container boundary.
   */
  @Bean
  public JwtDecoder jwtDecoder(
      @Value("${las.keycloak.resource-server.jwk-set-uri}") String jwkSetUri,
      @Value("${las.keycloak.resource-server.issuer-uri}") String issuerUri) {
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
    decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuerUri));
    return decoder;
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers("/api/v1/jurisdiction-profile", "/actuator/health")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {}));
    return http.build();
  }
}
