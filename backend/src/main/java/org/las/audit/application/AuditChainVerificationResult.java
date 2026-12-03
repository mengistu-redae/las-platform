package org.las.audit.application;

public record AuditChainVerificationResult(boolean intact, Long brokenAtSeq, String reason) {

  public static AuditChainVerificationResult ok() {
    return new AuditChainVerificationResult(true, null, null);
  }

  public static AuditChainVerificationResult brokenAt(long seq, String reason) {
    return new AuditChainVerificationResult(false, seq, reason);
  }
}
