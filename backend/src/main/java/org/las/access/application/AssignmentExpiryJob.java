package org.las.access.application;

import java.time.LocalDate;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Nightly job ending assignments that reach their end date (AC-10, Section 8.5 item 8). */
@Component
public class AssignmentExpiryJob {

  private final AssignmentService assignmentService;

  public AssignmentExpiryJob(AssignmentService assignmentService) {
    this.assignmentService = assignmentService;
  }

  @Scheduled(cron = "0 0 1 * * *")
  @SchedulerLock(name = "assignmentExpiry", lockAtLeastFor = "PT1M", lockAtMostFor = "PT30M")
  public void expireDueAssignments() {
    assignmentService.expireDueAssignments(LocalDate.now());
  }
}
