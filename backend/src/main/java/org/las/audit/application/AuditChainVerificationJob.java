package org.las.audit.application;

import java.util.List;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.las.audit.api.AuditChainBroken;
import org.las.audit.infrastructure.AuditEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Nightly job recomputing the whole audit hash chain (Section 8.3: "A nightly job recomputes the
 * chain. Any break raises AuditChainBroken"). No notification channel exists yet (the {@code
 * notifications} module lands in M9), so a break is logged and published for now.
 */
@Component
public class AuditChainVerificationJob {

  private static final Logger log = LoggerFactory.getLogger(AuditChainVerificationJob.class);

  private final AuditEventRepository repository;
  private final AuditChainVerifier verifier;
  private final ApplicationEventPublisher events;

  public AuditChainVerificationJob(
      AuditEventRepository repository,
      AuditChainVerifier verifier,
      ApplicationEventPublisher events) {
    this.repository = repository;
    this.verifier = verifier;
    this.events = events;
  }

  @Scheduled(cron = "0 0 2 * * *")
  @SchedulerLock(name = "auditChainVerification", lockAtLeastFor = "PT1M", lockAtMostFor = "PT30M")
  public void verifyChain() {
    List<AuditRow> rows =
        repository.findAllByOrderBySeqAsc().stream()
            .map(e -> new AuditRow(e.seq(), e.prevHash(), e.hash(), e.canonicalPayload()))
            .toList();

    AuditChainVerificationResult result = verifier.verify(rows);
    if (result.intact()) {
      log.info("Audit chain verification passed ({} rows)", rows.size());
    } else {
      log.error("Audit chain broken at seq={}: {}", result.brokenAtSeq(), result.reason());
      events.publishEvent(new AuditChainBroken(result.brokenAtSeq(), result.reason()));
    }
  }
}
