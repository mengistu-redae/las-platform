/**
 * The legacy record pipeline, from inventory to promotion, with provenance for every migrated
 * record.
 *
 * <p>Other modules may depend only on this module's {@code api} package (Section 4 of
 * docs/system-design.md). Everything else is internal and is enforced by the Spring Modulith
 * verification test.
 */
package org.las.migration;
