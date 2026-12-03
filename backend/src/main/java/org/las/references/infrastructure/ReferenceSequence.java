package org.las.references.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Atomic, gap-free (Section 9.4) per-type, per-year sequence backed by {@code ref.sequence}. */
@Component
public class ReferenceSequence {

  private final JdbcTemplate jdbcTemplate;

  public ReferenceSequence(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public long next(String refType, int year) {
    return jdbcTemplate.queryForObject(
        """
        INSERT INTO ref.sequence (ref_type, year, last_value) VALUES (?, ?, 1)
        ON CONFLICT (ref_type, year) DO UPDATE SET last_value = ref.sequence.last_value + 1
        RETURNING last_value
        """,
        Long.class,
        refType,
        year);
  }
}
