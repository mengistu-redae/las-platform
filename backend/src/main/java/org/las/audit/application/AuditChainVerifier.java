package org.las.audit.application;

import java.util.List;
import java.util.Objects;
import org.las.audit.infrastructure.AuditHasher;
import org.springframework.stereotype.Component;

/**
 * Recomputes the hash chain over an ordered list of {@code audit.event} rows and reports the first
 * break, if any (Section 8.3 of docs/system-design.md). A pure function over plain data —
 * deliberately independent of the database so a tampered row can be tested directly, without
 * needing to bypass the insert-only trigger.
 */
@Component
public class AuditChainVerifier {

  public AuditChainVerificationResult verify(List<AuditRow> rowsInSeqOrder) {
    String expectedPrevHash = null;
    for (AuditRow row : rowsInSeqOrder) {
      if (!Objects.equals(row.prevHash(), expectedPrevHash)) {
        return AuditChainVerificationResult.brokenAt(
            row.seq(), "prev_hash does not match the previous row's hash");
      }
      String recomputed = AuditHasher.hash(row.prevHash(), row.canonicalPayload());
      if (!recomputed.equals(row.hash())) {
        return AuditChainVerificationResult.brokenAt(
            row.seq(), "stored hash does not match the recomputed hash");
      }
      expectedPrevHash = row.hash();
    }
    return AuditChainVerificationResult.ok();
  }
}
