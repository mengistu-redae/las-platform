package org.las.configuration.web;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.configuration.application.FeatureAdminService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/features")
public class FeatureAdminController {

  private final FeatureAdminService featureAdminService;

  public FeatureAdminController(FeatureAdminService featureAdminService) {
    this.featureAdminService = featureAdminService;
  }

  public record ProposeFeature(
      @NotBlank String key,
      boolean enabled,
      @NotBlank String scopeType,
      String scopeId,
      @NotBlank String proposedBy,
      @NotBlank String reason) {}

  public record ConfirmFeature(@NotBlank String confirmedBy) {}

  @PostMapping
  @RequiresPermission(object = "SYSTEM", action = "CONFIGURE")
  public FeatureResponse propose(@RequestBody ProposeFeature body) {
    return FeatureResponse.from(
        featureAdminService.propose(
            body.key(),
            body.enabled(),
            body.scopeType(),
            body.scopeId(),
            body.proposedBy(),
            body.reason()));
  }

  @PostMapping("/{id}/confirm")
  @RequiresPermission(object = "SYSTEM", action = "CONFIGURE")
  public FeatureResponse confirm(@PathVariable UUID id, @RequestBody ConfirmFeature body) {
    return FeatureResponse.from(featureAdminService.confirm(id, body.confirmedBy()));
  }
}
