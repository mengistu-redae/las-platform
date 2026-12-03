package org.las.access.infrastructure;

import java.util.List;
import org.las.access.domain.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermission.Id> {

  @Query(
      "select rp from RolePermission rp where rp.id.roleCode in :roleCodes "
          + "and rp.id.object = :object and rp.id.action = :action")
  List<RolePermission> findMatching(
      @Param("roleCodes") List<String> roleCodes,
      @Param("object") String object,
      @Param("action") String action);
}
