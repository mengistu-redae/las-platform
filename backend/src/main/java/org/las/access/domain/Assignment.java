package org.las.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The operational request→approve→grant register (Section 8.5 of docs/system-design.md). */
@Entity
@Table(name = "assignment", schema = "iam")
public class Assignment {

  @Id private UUID id;

  @Column(name = "user_id")
  private String userId;

  @Column(name = "employee_id", nullable = false)
  private String employeeId;

  @Column(name = "bundle_code")
  private String bundleCode;

  @Column(name = "role_code")
  private String roleCode;

  @Column(name = "scope_type", nullable = false)
  private String scopeType;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(name = "scope_values")
  private String[] scopeValues;

  @Column(name = "valid_from", nullable = false)
  private LocalDate validFrom;

  @Column(name = "valid_to")
  private LocalDate validTo;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AssignmentStatus status;

  @Column(name = "requested_by", nullable = false)
  private String requestedBy;

  @Column(name = "approved_by")
  private String approvedBy;

  @Column(name = "granted_by")
  private String grantedBy;

  @Column(name = "control_acknowledged_by")
  private String controlAcknowledgedBy;

  @Column(name = "next_review_at", nullable = false)
  private LocalDate nextReviewAt;

  protected Assignment() {}

  public Assignment(
      String employeeId,
      String bundleCode,
      String roleCode,
      String scopeType,
      List<String> scopeValues,
      LocalDate validFrom,
      LocalDate validTo,
      String requestedBy) {
    this.id = UUID.randomUUID();
    this.employeeId = employeeId;
    this.bundleCode = bundleCode;
    this.roleCode = roleCode;
    this.scopeType = scopeType;
    this.scopeValues = scopeValues == null ? null : scopeValues.toArray(new String[0]);
    this.validFrom = validFrom;
    this.validTo = validTo;
    this.requestedBy = requestedBy;
    this.status = AssignmentStatus.REQUESTED;
    this.nextReviewAt = validFrom.plusMonths(6);
  }

  public void approve(String approvedBy, String controlAcknowledgedBy) {
    if (approvedBy.equals(requestedBy)) {
      throw new IllegalStateException("approvedBy must differ from requestedBy");
    }
    this.approvedBy = approvedBy;
    this.controlAcknowledgedBy = controlAcknowledgedBy;
  }

  public void grant(String grantedBy, String userId) {
    if (grantedBy.equals(approvedBy) || grantedBy.equals(requestedBy)) {
      throw new IllegalStateException("grantedBy must differ from requestedBy and approvedBy");
    }
    this.grantedBy = grantedBy;
    this.userId = userId;
    this.status = AssignmentStatus.ACTIVE;
  }

  public void expire() {
    this.status = AssignmentStatus.EXPIRED;
  }

  public UUID id() {
    return id;
  }

  public String employeeId() {
    return employeeId;
  }

  public String userId() {
    return userId;
  }

  public String bundleCode() {
    return bundleCode;
  }

  public String roleCode() {
    return roleCode;
  }

  public String scopeType() {
    return scopeType;
  }

  public List<String> scopeValues() {
    return scopeValues == null ? List.of() : List.of(scopeValues);
  }

  public AssignmentStatus status() {
    return status;
  }

  public LocalDate validTo() {
    return validTo;
  }

  public String requestedBy() {
    return requestedBy;
  }

  public String approvedBy() {
    return approvedBy;
  }
}
