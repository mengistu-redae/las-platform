package org.las.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sod_rule", schema = "iam")
public class SodRule {

  @Id private Integer id;

  @Column(name = "role_a_pattern", nullable = false)
  private String roleAPattern;

  @Column(name = "role_b_pattern", nullable = false)
  private String roleBPattern;

  @Column(nullable = false)
  private String rule; // PROHIBITED, CONDITIONAL

  @Column(name = "control_code")
  private String controlCode;

  @Column(nullable = false)
  private String risk;

  protected SodRule() {}

  /** For tests: in the running system, rules are generic seed data (Flyway, Annex B v1.0). */
  public SodRule(
      Integer id,
      String roleAPattern,
      String roleBPattern,
      String rule,
      String controlCode,
      String risk) {
    this.id = id;
    this.roleAPattern = roleAPattern;
    this.roleBPattern = roleBPattern;
    this.rule = rule;
    this.controlCode = controlCode;
    this.risk = risk;
  }

  public Integer id() {
    return id;
  }

  public String roleAPattern() {
    return roleAPattern;
  }

  public String roleBPattern() {
    return roleBPattern;
  }

  public boolean isProhibited() {
    return "PROHIBITED".equals(rule);
  }

  public boolean isConditional() {
    return "CONDITIONAL".equals(rule);
  }

  public String controlCode() {
    return controlCode;
  }

  public String risk() {
    return risk;
  }
}
