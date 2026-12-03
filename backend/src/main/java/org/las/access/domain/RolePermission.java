package org.las.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "role_permission", schema = "iam")
public class RolePermission {

  @EmbeddedId private Id id;

  protected RolePermission() {}

  public String roleCode() {
    return id.roleCode;
  }

  public String object() {
    return id.object;
  }

  public String action() {
    return id.action;
  }

  @Embeddable
  public static class Id implements Serializable {
    @Column(name = "role_code")
    private String roleCode;

    private String object;
    private String action;

    protected Id() {}

    @Override
    public boolean equals(Object o) {
      if (!(o instanceof Id other)) return false;
      return Objects.equals(roleCode, other.roleCode)
          && Objects.equals(object, other.object)
          && Objects.equals(action, other.action);
    }

    @Override
    public int hashCode() {
      return Objects.hash(roleCode, object, action);
    }
  }
}
