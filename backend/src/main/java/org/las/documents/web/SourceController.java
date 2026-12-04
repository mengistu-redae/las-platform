package org.las.documents.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.documents.api.IssuedSource;
import org.las.documents.application.SourceService;
import org.las.shared.api.CurrentUser;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sources")
public class SourceController {

  private final SourceService sourceService;

  public SourceController(SourceService sourceService) {
    this.sourceService = sourceService;
  }

  public record CreateSource(
      @NotBlank String sourceType,
      @NotNull UUID documentId,
      String description,
      LocalDate issuedDate) {}

  @PostMapping
  @RequiresPermission(object = "FRONT_OFFICE", action = "CREATE_EDIT")
  public IssuedSource create(@RequestBody CreateSource body) {
    return sourceService.create(
        body.sourceType(),
        body.documentId(),
        body.description(),
        body.issuedDate(),
        CurrentUser.id());
  }
}
