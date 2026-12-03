package org.las.access.web;

import java.util.UUID;
import org.las.access.domain.Assignment;

public record AssignmentResponse(
    UUID id, String employeeId, String userId, String bundleCode, String roleCode, String status) {

  public static AssignmentResponse from(Assignment a) {
    return new AssignmentResponse(
        a.id(), a.employeeId(), a.userId(), a.bundleCode(), a.roleCode(), a.status().name());
  }
}
