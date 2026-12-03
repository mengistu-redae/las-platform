package org.las.references.application;

import java.math.BigInteger;

/**
 * ISO 7064 MOD 97-10 check digits (Section 9.4 of docs/system-design.md) — the same algorithm IBAN
 * uses: letters map to A=10..Z=35, the numeral (base + "00") mod 97 gives a remainder {@code r},
 * and the check digits are {@code 98 - r}. A correctly-formed number's full numeral (base + its
 * real check digits) always has remainder 1 mod 97, which is what {@link #isValid} checks.
 */
public final class ReferenceNumberFormat {

  private static final BigInteger NINETY_SEVEN = BigInteger.valueOf(97);

  private ReferenceNumberFormat() {}

  /** Builds {@code {prefix}-{year}-{seq, zero-padded to 6}-{2 check digits}}. */
  public static String format(String typePrefix, int year, long sequence) {
    String base = "%s-%d-%06d".formatted(typePrefix, year, sequence);
    String checkDigits = computeCheckDigits(base);
    return base + "-" + checkDigits;
  }

  public static String computeCheckDigits(String base) {
    BigInteger numeral = new BigInteger(toNumeral(base) + "00");
    int remainder = numeral.mod(NINETY_SEVEN).intValue();
    int check = 98 - remainder;
    return "%02d".formatted(check);
  }

  /** Returns false for a mistyped number (Section 9.4: "mistyped numbers are rejected"). */
  public static boolean isValid(String fullReferenceNumber) {
    String numeral = toNumeral(fullReferenceNumber);
    if (numeral.isEmpty()) {
      return false;
    }
    return new BigInteger(numeral).mod(NINETY_SEVEN).intValue() == 1;
  }

  private static String toNumeral(String s) {
    StringBuilder sb = new StringBuilder();
    for (char c : s.toUpperCase().toCharArray()) {
      if (Character.isDigit(c)) {
        sb.append(c);
      } else if (c >= 'A' && c <= 'Z') {
        sb.append(c - 'A' + 10);
      }
    }
    return sb.toString();
  }
}
