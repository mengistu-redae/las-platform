package org.las.shared.domain;

import java.util.UUID;

/** A spatial unit's internal identifier (Section 5.2 of docs/system-design.md). */
public record ParcelId(UUID value) {

  public ParcelId {
    if (value == null) {
      throw new IllegalArgumentException("ParcelId value must not be null");
    }
  }

  public static ParcelId of(UUID value) {
    return new ParcelId(value);
  }

  public static ParcelId of(String value) {
    return new ParcelId(UUID.fromString(value));
  }

  public static ParcelId newId() {
    return new ParcelId(UUID.randomUUID());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
