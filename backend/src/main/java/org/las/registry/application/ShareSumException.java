package org.las.registry.application;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/**
 * Section 5.3: "At any moment, the active shares of the holders of one right must sum to exactly
 * 1."
 */
public class ShareSumException extends LasException {
  public ShareSumException(String message) {
    super("RRR_SHARES_DO_NOT_SUM_TO_ONE", HttpStatus.BAD_REQUEST, message);
  }
}
