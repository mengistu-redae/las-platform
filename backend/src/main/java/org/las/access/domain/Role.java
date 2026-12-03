package org.las.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "role", schema = "iam")
public class Role {

  @Id private String code;

  @Column(nullable = false)
  private String module;

  @Column(name = "role_type", nullable = false)
  private String roleType;

  @Column(name = "default_scope", nullable = false)
  private String defaultScope;

  @Column(name = "personal_data_level", nullable = false)
  private String personalDataLevel;

  @Column(nullable = false)
  private String risk;

  @Column(nullable = false)
  private String description;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "matrix_version", nullable = false)
  private String matrixVersion;

  protected Role() {}

  /**
   * For tests: {@code Role} rows are otherwise seed data, never constructed by application code.
   */
  public Role(String code, String module, String roleType) {
    this.code = code;
    this.module = module;
    this.roleType = roleType;
  }

  public String code() {
    return code;
  }

  public String module() {
    return module;
  }

  public String roleType() {
    return roleType;
  }

  public String personalDataLevel() {
    return personalDataLevel;
  }
}
