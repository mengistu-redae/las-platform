package org.las.configuration.web;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.configuration.application.SettingsAdminService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/settings")
public class SettingsAdminController {

  private final SettingsAdminService settingsAdminService;

  public SettingsAdminController(SettingsAdminService settingsAdminService) {
    this.settingsAdminService = settingsAdminService;
  }

  public record ProposeSetting(
      @NotBlank String key,
      @NotBlank String scopeType,
      String scopeId,
      @NotBlank String valueJson,
      String legalReference,
      @NotBlank String proposedBy,
      @NotBlank String reason) {}

  public record ConfirmSetting(@NotBlank String confirmedBy) {}

  @PostMapping
  @RequiresPermission(object = "SYSTEM", action = "CONFIGURE")
  public SettingValueResponse propose(@RequestBody ProposeSetting body) {
    return SettingValueResponse.from(
        settingsAdminService.propose(
            body.key(),
            body.scopeType(),
            body.scopeId(),
            body.valueJson(),
            body.legalReference(),
            body.proposedBy(),
            body.reason()));
  }

  @PostMapping("/{id}/confirm")
  @RequiresPermission(object = "SYSTEM", action = "CONFIGURE")
  public SettingValueResponse confirm(@PathVariable UUID id, @RequestBody ConfirmSetting body) {
    return SettingValueResponse.from(settingsAdminService.confirm(id, body.confirmedBy()));
  }
}
