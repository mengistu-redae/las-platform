package org.las.audit.infrastructure;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * {@code hash = SHA-256(prev_hash || canonical_json(row without hash))} (Section 8.3 of
 * docs/system-design.md). "Canonical JSON" here is a fixed-order, fixed-delimiter concatenation of
 * the row's fields — sufficient for tamper detection since both sides of every comparison are
 * produced by this same method.
 */
public final class AuditHasher {

  private static final String FIELD_SEPARATOR = ""; // unit separator, won't occur in text

  private AuditHasher() {}

  public static String canonicalPayload(
      String actorId,
      String actorRoles,
      String action,
      String permission,
      String entityType,
      String entityId,
      String beforeJson,
      String afterJson,
      String reason,
      String decisionRef,
      String requestId,
      String clientIp,
      String deviceId,
      String userAgent,
      String authSessionId,
      Instant occurredAt) {
    return Stream.of(
            actorId,
            actorRoles,
            action,
            permission,
            entityType,
            entityId,
            beforeJson,
            afterJson,
            reason,
            decisionRef,
            requestId,
            clientIp,
            deviceId,
            userAgent,
            authSessionId,
            occurredAt == null ? null : occurredAt.toString())
        .map(v -> v == null ? "" : v)
        .collect(Collectors.joining(FIELD_SEPARATOR));
  }

  public static String hash(String prevHash, String canonicalPayload) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update((prevHash == null ? "" : prevHash).getBytes(StandardCharsets.UTF_8));
      digest.update(canonicalPayload.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 not available", e);
    }
  }
}
