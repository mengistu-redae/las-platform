package org.las.access.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.List;

@Entity
@Table(name = "bundle", schema = "iam")
public class Bundle {

  @Id private String code;

  @Column(name = "job_title_en", nullable = false)
  private String jobTitleEn;

  @Column(name = "job_title_ti")
  private String jobTitleTi;

  @Column(name = "default_scope", nullable = false)
  private String defaultScope;

  private String notes;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "bundle_role",
      schema = "iam",
      joinColumns = @JoinColumn(name = "bundle_code"))
  @Column(name = "role_code")
  private List<String> roleCodes = new java.util.ArrayList<>();

  protected Bundle() {}

  public Bundle(String code, String jobTitleEn, String defaultScope) {
    this.code = code;
    this.jobTitleEn = jobTitleEn;
    this.defaultScope = defaultScope;
  }

  public String code() {
    return code;
  }

  public List<String> roleCodes() {
    return roleCodes;
  }

  public void addRole(String roleCode) {
    roleCodes.add(roleCode);
  }
}
