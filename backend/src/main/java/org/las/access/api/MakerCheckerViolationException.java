package org.las.access.api;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/** The same person acted twice where a different actor was required (AC-02, Section 8.5). */
public class MakerCheckerViolationException extends LasException {
  public MakerCheckerViolationException(String message) {
    super("MAKER_CHECKER_VIOLATION", HttpStatus.CONFLICT, message);
  }
}
