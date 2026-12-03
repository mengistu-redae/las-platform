package org.las.shared.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Keycloak (OIDC/OAuth2) as the resource server (Section 8.2). Authorisation itself is decided by
 * the {@code access} module's {@code @RequiresPermission}, not by this filter chain — this only
 * establishes "is there a valid token" and leaves the public endpoints open.
 *
 * <p>Inactive under the {@code test} profile: integration tests that don't exercise security itself
 * (e.g. the Flyway-migration/DB smoke test) would otherwise need a reachable Keycloak just to
 * resolve a {@link org.springframework.security.oauth2.jwt.JwtDecoder} at startup. See {@code
 * TestSecurityConfig}.
 */
@Configuration
@Profile("!test")
public class SecurityConfig {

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
