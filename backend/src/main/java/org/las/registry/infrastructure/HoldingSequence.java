package org.las.registry.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Atomic, gap-free running counter for {@code holding_no}, backed by {@code
 * registry.holding_sequence}.
 */
@Component
public class HoldingSequence {

  private final JdbcTemplate jdbcTemplate;

  public HoldingSequence(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public long next() {
    return jdbcTemplate.queryForObject(
        """
        INSERT INTO registry.holding_sequence (singleton, last_value) VALUES (true, 1)
        ON CONFLICT (singleton) DO UPDATE SET last_value = registry.holding_sequence.last_value + 1
        RETURNING last_value
        """,
        Long.class);
  }
}
