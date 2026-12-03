package org.las.access.api;

import java.util.UUID;

public record AssignmentExpired(UUID assignmentId, String userId, String employeeId) {}
