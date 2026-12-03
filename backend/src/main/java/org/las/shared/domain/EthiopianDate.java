package org.las.shared.domain;

import java.time.LocalDate;

/**
 * A date in the Ethiopian calendar (13 months: twelve of 30 days plus Pagume of 5 or 6 days),
 * displayed to staff by default per Section 5.3 of docs/system-design.md ("Displayed in the
 * Ethiopian calendar by default, with Gregorian on request").
 *
 * <p>Anchored on the well-documented equivalence of the Ethiopian Millennium: 1 Meskerem 2000
 * (Ethiopian) fell on 11 September 2007 (Gregorian). A year is a leap year (Pagume has 6 days) when
 * {@code year % 4 == 3}.
 */
public record EthiopianDate(int year, int month, int day) {

  private static final LocalDate ANCHOR_GREGORIAN = LocalDate.of(2007, 9, 11);
  private static final int ANCHOR_ETHIOPIAN_YEAR = 2000;
  private static final long ANCHOR_ETHIOPIAN_DAY_COUNT = dayCount(ANCHOR_ETHIOPIAN_YEAR, 1, 1);
  private static final long EPOCH_OFFSET =
      ANCHOR_GREGORIAN.toEpochDay() - ANCHOR_ETHIOPIAN_DAY_COUNT;

  public EthiopianDate {
    if (month < 1 || month > 13) {
      throw new IllegalArgumentException("Ethiopian month must be 1-13, was " + month);
    }
    int maxDay = month == 13 ? (isLeap(year) ? 6 : 5) : 30;
    if (day < 1 || day > maxDay) {
      throw new IllegalArgumentException(
          "Ethiopian day must be 1-%d for month %d, was %d".formatted(maxDay, month, day));
    }
  }

  public static boolean isLeap(int ethiopianYear) {
    return Math.floorMod(ethiopianYear, 4) == 3;
  }

  public static EthiopianDate fromGregorian(LocalDate gregorian) {
    long ethiopianDayCount = gregorian.toEpochDay() - EPOCH_OFFSET;

    int year = (int) (ethiopianDayCount / 365) + 1;
    while (dayCount(year, 1, 1) > ethiopianDayCount) {
      year--;
    }
    while (dayCount(year + 1, 1, 1) <= ethiopianDayCount) {
      year++;
    }

    long dayOfYear = ethiopianDayCount - dayCount(year, 1, 1); // 0-indexed
    int month = (int) (dayOfYear / 30) + 1;
    int day = (int) (dayOfYear % 30) + 1;
    return new EthiopianDate(year, month, day);
  }

  public LocalDate toGregorian() {
    long ethiopianDayCount = dayCount(year, month, day);
    return LocalDate.ofEpochDay(ethiopianDayCount + EPOCH_OFFSET);
  }

  /** Days from Ethiopian (1,1,1) to this date, inclusive of leap days in full years before it. */
  private static long dayCount(int year, int month, int day) {
    long leapDaysBefore = Math.floorDiv(year, 4);
    return (long) (year - 1) * 365 + leapDaysBefore + (long) (month - 1) * 30 + (day - 1);
  }
}
