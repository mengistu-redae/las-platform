package org.las.cadastre.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Atomic, gap-free per-kebele sequence backed by {@code cadastre.parcel_sequence}. */
@Component
public class ParcelSequence {

  private final JdbcTemplate jdbcTemplate;

  public ParcelSequence(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public long next(String kebeleCode) {
    return jdbcTemplate.queryForObject(
        """
        INSERT INTO cadastre.parcel_sequence (kebele_code, last_value) VALUES (?, 1)
        ON CONFLICT (kebele_code) DO UPDATE SET last_value = cadastre.parcel_sequence.last_value + 1
        RETURNING last_value
        """,
        Long.class,
        kebeleCode);
  }
}
