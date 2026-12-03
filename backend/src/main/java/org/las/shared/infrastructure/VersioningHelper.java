package org.las.shared.infrastructure;

import java.util.function.Consumer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Closes the current version of a legal record and saves the new one, in the caller's transaction
 * (Section 5.3 of docs/system-design.md: "a change closes the current version ... and inserts a new
 * one in the same database transaction"). Requires an existing transaction — legal writes must
 * never run outside one.
 *
 * @param <T> the versioned entity type
 */
@Component
public class VersioningHelper<T> {

  @Transactional(propagation = Propagation.MANDATORY)
  public void replace(T current, Consumer<T> closeCurrent, T next, Consumer<T> save) {
    closeCurrent.accept(current);
    save.accept(current);
    save.accept(next);
  }
}
