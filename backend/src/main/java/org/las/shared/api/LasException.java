package org.las.shared.api;

import org.springframework.http.HttpStatus;

/** Base for domain exceptions carrying a stable error code and HTTP status (Section 7.1). */
public abstract class LasException extends RuntimeException {

  private final String errorCode;
  private final HttpStatus status;

  protected LasException(String errorCode, HttpStatus status, String message) {
    super(message);
    this.errorCode = errorCode;
    this.status = status;
  }

  public String errorCode() {
    return errorCode;
  }

  public HttpStatus status() {
    return status;
  }
}
