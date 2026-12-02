/**
 * The role model: roles, permission ticks, segregation-of-duties rules, job bundles and scoped,
 * time-limited user assignments.
 *
 * <p>Other modules may depend only on this module's {@code api} package (Section 4 of
 * docs/system-design.md). Everything else is internal and is enforced by the Spring Modulith
 * verification test.
 */
package org.las.access;
