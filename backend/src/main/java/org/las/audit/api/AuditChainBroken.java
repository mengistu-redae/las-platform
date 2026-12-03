package org.las.audit.api;

/** Published when the nightly verification job finds a break in the audit hash chain. */
public record AuditChainBroken(long brokenAtSeq, String reason) {}
