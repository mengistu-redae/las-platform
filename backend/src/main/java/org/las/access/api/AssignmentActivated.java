package org.las.access.api;

import java.util.UUID;

public record AssignmentActivated(UUID assignmentId, String userId, String employeeId) {}
