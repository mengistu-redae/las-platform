package org.las.access.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.las.access.domain.Assignment;
import org.las.access.domain.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

  List<Assignment> findByEmployeeIdAndStatus(String employeeId, AssignmentStatus status);

  List<Assignment> findByUserIdAndStatus(String userId, AssignmentStatus status);

  List<Assignment> findByStatusAndValidToBefore(AssignmentStatus status, LocalDate date);
}
