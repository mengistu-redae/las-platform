package org.las.access.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.las.access.domain.Role;

class SodPatternMatcherTest {

  @Test
  void matchesAnExactRoleCode() {
    Role role = new Role("REG_Transfer_Approver", "Registry", "CHECKER");

    assertThat(SodPatternMatcher.matches("REG_Transfer_Approver", role)).isTrue();
    assertThat(SodPatternMatcher.matches("REG_Transfer_User", role)).isFalse();
  }

  @Test
  void matchesAWildcardPattern() {
    assertThat(
            SodPatternMatcher.matches(
                "REG_%_Approver", new Role("REG_Mutation_Approver", "Registry", "CHECKER")))
        .isTrue();
    assertThat(
            SodPatternMatcher.matches(
                "REG_%_Approver", new Role("REG_Void", "Registry", "SPECIAL")))
        .isFalse();
    assertThat(
            SodPatternMatcher.matches(
                "AUD_%", new Role("AUD_Ethics_Viewer", "Oversight", "VIEWER")))
        .isTrue();
  }

  @Test
  void matchesByRoleType() {
    assertThat(
            SodPatternMatcher.matches(
                "TYPE:Checker", new Role("SYS_Access_Approver", "System", "CHECKER")))
        .isTrue();
    assertThat(
            SodPatternMatcher.matches(
                "TYPE:Checker", new Role("SYS_User_Admin", "System", "ADMIN")))
        .isFalse();
  }

  @Test
  void matchesEveryRoleOutsideAModule() {
    assertThat(
            SodPatternMatcher.matches(
                "MODULE_NOT:System", new Role("REG_Void", "Registry", "SPECIAL")))
        .isTrue();
    assertThat(
            SodPatternMatcher.matches(
                "MODULE_NOT:System", new Role("SYS_Security_Admin", "System", "ADMIN")))
        .isFalse();
  }
}
