package org.las.references.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReferenceNumberFormatTest {

  @Test
  void aGeneratedNumberValidates() {
    String refNo = ReferenceNumberFormat.format("DOC", 2026, 456);

    assertThat(refNo).startsWith("DOC-2026-000456-");
    assertThat(ReferenceNumberFormat.isValid(refNo)).isTrue();
  }

  @Test
  void aSingleMistypedDigitIsRejected() {
    String refNo = ReferenceNumberFormat.format("DOC", 2026, 456);
    String tampered = refNo.replaceFirst("456", "457");

    assertThat(ReferenceNumberFormat.isValid(tampered)).isFalse();
  }

  @Test
  void differentSequencesProduceDifferentNumbers() {
    String a = ReferenceNumberFormat.format("DOC", 2026, 1);
    String b = ReferenceNumberFormat.format("DOC", 2026, 2);

    assertThat(a).isNotEqualTo(b);
    assertThat(ReferenceNumberFormat.isValid(a)).isTrue();
    assertThat(ReferenceNumberFormat.isValid(b)).isTrue();
  }

  @Test
  void checkDigitsAreAlwaysTwoDigits() {
    for (long seq = 1; seq < 200; seq++) {
      String refNo = ReferenceNumberFormat.format("DOC", 2026, seq);
      String checkDigits = refNo.substring(refNo.length() - 2);
      assertThat(checkDigits).matches("\\d{2}");
      assertThat(ReferenceNumberFormat.isValid(refNo)).as("seq=%d", seq).isTrue();
    }
  }
}
