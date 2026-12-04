package org.las.configuration.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "setting_definition", schema = "cfg")
public class SettingDefinition {

  @Id private String key;

  @Column(name = "data_type", nullable = false)
  private String dataType;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "json_schema", nullable = false)
  private String jsonSchema;

  @Column(name = "allowed_scopes", nullable = false)
  private String allowedScopes;

  @Column(nullable = false)
  private String category;

  @Column(name = "legal_reference_required", nullable = false)
  private boolean legalReferenceRequired;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "default_value", nullable = false)
  private String defaultValue;

  @Column(name = "description_en", nullable = false)
  private String descriptionEn;

  @Column(name = "description_ti", nullable = false)
  private String descriptionTi;

  protected SettingDefinition() {}

  /**
   * For tests: in the running system, definitions are seed data (Flyway), never
   * application-created.
   */
  public SettingDefinition(
      String key,
      String dataType,
      String jsonSchema,
      String allowedScopes,
      String category,
      boolean legalReferenceRequired,
      String defaultValue,
      String descriptionEn,
      String descriptionTi) {
    this.key = key;
    this.dataType = dataType;
    this.jsonSchema = jsonSchema;
    this.allowedScopes = allowedScopes;
    this.category = category;
    this.legalReferenceRequired = legalReferenceRequired;
    this.defaultValue = defaultValue;
    this.descriptionEn = descriptionEn;
    this.descriptionTi = descriptionTi;
  }

  public String key() {
    return key;
  }

  public String jsonSchema() {
    return jsonSchema;
  }

  public String allowedScopes() {
    return allowedScopes;
  }

  public boolean legalReferenceRequired() {
    return legalReferenceRequired;
  }

  public String defaultValue() {
    return defaultValue;
  }
}
