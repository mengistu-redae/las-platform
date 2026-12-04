package org.las.cadastre.application;

/** {@code {jurisdiction}-{kebele}-{seq:04d}}, e.g. "XYZ-03-0457" (Section 5.2). */
public final class ParcelNumberFormat {

  private ParcelNumberFormat() {}

  public static String format(String jurisdictionCode, String kebeleCode, long sequence) {
    return "%s-%s-%04d".formatted(jurisdictionCode, kebeleCode, sequence);
  }
}
