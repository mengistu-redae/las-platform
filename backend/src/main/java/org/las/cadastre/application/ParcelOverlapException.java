package org.las.cadastre.application;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/** Section 5.3: "Registered parcels must not overlap by more than a configurable tolerance." */
public class ParcelOverlapException extends LasException {
  public ParcelOverlapException(String message) {
    super("PARCEL_OVERLAP", HttpStatus.CONFLICT, message);
  }
}
