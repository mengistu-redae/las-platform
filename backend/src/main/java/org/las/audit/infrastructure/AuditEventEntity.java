package org.las.audit.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "event", schema = "audit")
public class AuditEventEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long seq;

  @Column(nullable = false)
  private Instant occurredAt;

  @Column(name = "actor_id", nullable = false)
  private String actorId;

  @Column(name = "actor_roles")
  private String actorRoles;

  @Column(nullable = false)
  private String action;

  private String permission;

  @Column(name = "entity_type", nullable = false)
  private String entityType;

  @Column(name = "entity_id", nullable = false)
  private String entityId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "before_json")
  private String beforeJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "after_json")
  private String afterJson;

  private String reason;

  @Column(name = "decision_ref")
  private String decisionRef;

  @Column(name = "request_id")
  private String requestId;

  @Column(name = "client_ip")
  private String clientIp;

  @Column(name = "device_id")
  private String deviceId;

  @Column(name = "user_agent")
  private String userAgent;

  @Column(name = "auth_session_id")
  private String authSessionId;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "prev_hash", length = 64)
  private String prevHash;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(nullable = false, length = 64)
  private String hash;

  protected AuditEventEntity() {}

  public AuditEventEntity(
      Instant occurredAt,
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
      String prevHash,
      String hash) {
    this.occurredAt = occurredAt;
    this.actorId = actorId;
    this.actorRoles = actorRoles;
    this.action = action;
    this.permission = permission;
    this.entityType = entityType;
    this.entityId = entityId;
    this.beforeJson = beforeJson;
    this.afterJson = afterJson;
    this.reason = reason;
    this.decisionRef = decisionRef;
    this.requestId = requestId;
    this.clientIp = clientIp;
    this.deviceId = deviceId;
    this.userAgent = userAgent;
    this.authSessionId = authSessionId;
    this.prevHash = prevHash;
    this.hash = hash;
  }

  public Long seq() {
    return seq;
  }

  public Instant occurredAt() {
    return occurredAt;
  }

  public String actorId() {
    return actorId;
  }

  public String action() {
    return action;
  }

  public String entityType() {
    return entityType;
  }

  public String entityId() {
    return entityId;
  }

  public String prevHash() {
    return prevHash;
  }

  public String hash() {
    return hash;
  }

  /** The fields that go into the hash, in a fixed order — must match {@code AuditHasher}. */
  public String canonicalPayload() {
    return AuditHasher.canonicalPayload(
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
        occurredAt);
  }
}
