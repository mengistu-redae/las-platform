package org.las.access.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.access.application.AssignmentService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/assignments")
public class AssignmentController {

  private final AssignmentService assignmentService;

  public AssignmentController(AssignmentService assignmentService) {
    this.assignmentService = assignmentService;
  }

  public record RequestAssignment(
      @NotBlank String employeeId,
      String bundleCode,
      String roleCode,
      @NotBlank String scopeType,
      java.util.List<String> scopeValues,
      @NotNull LocalDate validFrom,
      LocalDate validTo,
      @NotBlank String requestedBy) {}

  public record ApproveAssignment(@NotBlank String approvedBy, String controlAcknowledgedBy) {}

  public record GrantAssignment(@NotBlank String grantedBy, @NotBlank String username) {}

  @PostMapping
  public AssignmentResponse request(@RequestBody RequestAssignment body) {
    return AssignmentResponse.from(
        assignmentService.request(
            body.employeeId(),
            body.bundleCode(),
            body.roleCode(),
            body.scopeType(),
            body.scopeValues(),
            body.validFrom(),
            body.validTo(),
            body.requestedBy()));
  }

  @PostMapping("/{id}/approve")
  @RequiresPermission(object = "SYSTEM", action = "APPROVE_REJECT")
  public AssignmentResponse approve(@PathVariable UUID id, @RequestBody ApproveAssignment body) {
    return AssignmentResponse.from(
        assignmentService.approve(id, body.approvedBy(), body.controlAcknowledgedBy()));
  }

  @PostMapping("/{id}/grant")
  @RequiresPermission(object = "SYSTEM", action = "CONFIGURE")
  public AssignmentResponse grant(@PathVariable UUID id, @RequestBody GrantAssignment body) {
    return AssignmentResponse.from(assignmentService.grant(id, body.grantedBy(), body.username()));
  }
}
