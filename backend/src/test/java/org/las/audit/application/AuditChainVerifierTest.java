package org.las.audit.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.las.audit.infrastructure.AuditHasher;

class AuditChainVerifierTest {

  private final AuditChainVerifier verifier = new AuditChainVerifier();

  @Test
  void intactChainVerifies() {
    String h1 = AuditHasher.hash(null, "payload-1");
    String h2 = AuditHasher.hash(h1, "payload-2");
    String h3 = AuditHasher.hash(h2, "payload-3");

    var result =
        verifier.verify(
            java.util.List.of(
                new AuditRow(1, null, h1, "payload-1"),
                new AuditRow(2, h1, h2, "payload-2"),
                new AuditRow(3, h2, h3, "payload-3")));

    assertThat(result.intact()).isTrue();
  }

  @Test
  void detectsATamperedRow() {
    String h1 = AuditHasher.hash(null, "payload-1");
    String h2 = AuditHasher.hash(h1, "payload-2");
    String h3 = AuditHasher.hash(h2, "payload-3");

    // Row 2's payload was changed after the fact; its stored hash no longer matches.
    var result =
        verifier.verify(
            java.util.List.of(
                new AuditRow(1, null, h1, "payload-1"),
                new AuditRow(2, h1, h2, "payload-2-TAMPERED"),
                new AuditRow(3, h2, h3, "payload-3")));

    assertThat(result.intact()).isFalse();
    assertThat(result.brokenAtSeq()).isEqualTo(2);
  }

  @Test
  void detectsADiscontinuityInThePrevHashChain() {
    String h1 = AuditHasher.hash(null, "payload-1");
    String h2 = AuditHasher.hash(h1, "payload-2");

    var result =
        verifier.verify(
            java.util.List.of(
                new AuditRow(1, null, h1, "payload-1"),
                new AuditRow(2, "not-the-real-prev-hash", h2, "payload-2")));

    assertThat(result.intact()).isFalse();
    assertThat(result.brokenAtSeq()).isEqualTo(2);
  }
}
