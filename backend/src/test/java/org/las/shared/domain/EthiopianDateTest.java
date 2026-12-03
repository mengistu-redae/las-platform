package org.las.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class EthiopianDateTest {

  @Test
  void anchorsOnTheEthiopianMillennium() {
    // 1 Meskerem 2000 (Ethiopian) fell on 11 September 2007 (Gregorian) — the widely reported
    // "Ethiopian Millennium".
    EthiopianDate millennium = EthiopianDate.fromGregorian(LocalDate.of(2007, 9, 11));

    assertThat(millennium).isEqualTo(new EthiopianDate(2000, 1, 1));
  }

  @Test
  void roundTripsThroughTenThousandConsecutiveDays() {
    LocalDate start = LocalDate.of(1990, 1, 1);
    IntStream.range(0, 10_000)
        .mapToObj(start::plusDays)
        .forEach(
            gregorian -> {
              EthiopianDate ethiopian = EthiopianDate.fromGregorian(gregorian);
              assertThat(ethiopian.toGregorian())
                  .as("round trip for %s", gregorian)
                  .isEqualTo(gregorian);
            });
  }

  @Test
  void leapYearPagumeHasSixDays() {
    assertThat(EthiopianDate.isLeap(2015)).isTrue();
    assertThat(new EthiopianDate(2015, 13, 6).toGregorian()).isNotNull();
  }

  @Test
  void nonLeapYearPagumeHasFiveDays() {
    assertThat(EthiopianDate.isLeap(2016)).isFalse();

    assertThatThrownBy(() -> new EthiopianDate(2016, 13, 6))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
