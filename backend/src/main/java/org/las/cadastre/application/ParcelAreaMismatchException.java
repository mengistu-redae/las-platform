package org.las.cadastre.application;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/**
 * Section 5.5: "The children's total area must equal the parents' total area within the tolerance
 * of the accuracy class. Otherwise the change needs a correction approval."
 */
public class ParcelAreaMismatchException extends LasException {
  public ParcelAreaMismatchException(String message) {
    super("PARCEL_AREA_MISMATCH", HttpStatus.CONFLICT, message);
  }
}
