package org.las.cadastre.application;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/**
 * Section 8.1: "every command re-checks the target parcel's kebele before it runs." A KEBELE-scoped
 * maker acting outside their assigned kebele(s).
 */
public class ParcelOutOfScopeException extends LasException {
  public ParcelOutOfScopeException(String kebeleCode) {
    super("PARCEL_OUT_OF_SCOPE", HttpStatus.FORBIDDEN, "Not permitted for kebele " + kebeleCode);
  }
}
