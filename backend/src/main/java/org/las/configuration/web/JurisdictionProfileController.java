package org.las.configuration.web;

import org.las.configuration.api.JurisdictionProfile;
import org.las.configuration.infrastructure.JurisdictionProfileLoader;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves the deployment's jurisdiction profile (town name, logo, locale) to the frontend shell.
 * Public and read-only: this is static deployment metadata, not a business object or personal data,
 * so it is not behind {@code @RequiresPermission} (Section 13, rule 14).
 */
@RestController
public class JurisdictionProfileController {

  private final JurisdictionProfileLoader loader;

  public JurisdictionProfileController(JurisdictionProfileLoader loader) {
    this.loader = loader;
  }

  @GetMapping("/api/v1/jurisdiction-profile")
  public ResponseEntity<JurisdictionProfile> get() {
    return loader
        .current()
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());
  }
}
