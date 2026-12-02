package org.las;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies the module boundaries of Section 4 of docs/system-design.md: other modules may depend
 * only on a module's {@code api} package.
 */
class ModuleStructureTest {

  @Test
  void verifiesModuleStructure() {
    ApplicationModules.of(LasApplication.class).verify();
  }
}
