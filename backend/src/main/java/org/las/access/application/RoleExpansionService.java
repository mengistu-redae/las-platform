package org.las.access.application;

import java.util.List;
import org.las.access.domain.Assignment;
import org.las.access.infrastructure.BundleRepository;
import org.springframework.stereotype.Service;

/** Expands an assignment (a bundle or a single role) to the role codes it actually grants. */
@Service
public class RoleExpansionService {

  private final BundleRepository bundles;

  public RoleExpansionService(BundleRepository bundles) {
    this.bundles = bundles;
  }

  public List<String> roleCodesOf(Assignment assignment) {
    if (assignment.roleCode() != null) {
      return List.of(assignment.roleCode());
    }
    return bundles
        .findById(assignment.bundleCode())
        .map(org.las.access.domain.Bundle::roleCodes)
        .orElse(List.of());
  }
}
