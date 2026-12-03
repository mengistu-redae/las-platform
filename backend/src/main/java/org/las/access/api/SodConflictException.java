package org.las.access.api;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/** Approving this assignment would create a prohibited segregation-of-duties pair (AC-03). */
public class SodConflictException extends LasException {
  public SodConflictException(String message) {
    super("SOD_PROHIBITED_PAIR", HttpStatus.CONFLICT, message);
  }
}
