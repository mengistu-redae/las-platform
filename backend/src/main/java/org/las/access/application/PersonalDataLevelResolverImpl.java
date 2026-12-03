package org.las.access.application;

import org.las.access.api.PersonalDataLevelResolver;
import org.las.access.domain.AssignmentStatus;
import org.las.access.infrastructure.AssignmentRepository;
import org.las.access.infrastructure.RoleRepository;
import org.las.shared.api.PersonalDataLevel;
import org.springframework.stereotype.Service;

@Service
public class PersonalDataLevelResolverImpl implements PersonalDataLevelResolver {

  private final AssignmentRepository assignments;
  private final RoleExpansionService roleExpansion;
  private final RoleRepository roles;

  public PersonalDataLevelResolverImpl(
      AssignmentRepository assignments, RoleExpansionService roleExpansion, RoleRepository roles) {
    this.assignments = assignments;
    this.roleExpansion = roleExpansion;
    this.roles = roles;
  }

  @Override
  public PersonalDataLevel resolve(String userId) {
    if (userId == null) {
      return PersonalDataLevel.NONE;
    }
    return assignments.findByUserIdAndStatus(userId, AssignmentStatus.ACTIVE).stream()
        .flatMap(a -> roleExpansion.roleCodesOf(a).stream())
        .map(roles::findById)
        .flatMap(java.util.Optional::stream)
        .map(r -> toLevel(r.personalDataLevel()))
        .max(java.util.Comparator.naturalOrder())
        .orElse(PersonalDataLevel.NONE);
  }

  private static PersonalDataLevel toLevel(String raw) {
    try {
      return PersonalDataLevel.valueOf(raw);
    } catch (IllegalArgumentException e) {
      return PersonalDataLevel.NONE;
    }
  }
}
