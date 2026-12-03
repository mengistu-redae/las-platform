package org.las.audit.application;

/** A row of {@code audit.event} reduced to exactly what the hash chain needs to verify. */
public record AuditRow(long seq, String prevHash, String hash, String canonicalPayload) {}
