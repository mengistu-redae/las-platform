package org.las.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** An amount of money. Version 1 only handles ETB (Section 2 of docs/system-design.md). */
public record Money(BigDecimal amount, String currency) {

  private static final int SCALE = 2;

  public Money {
    if (amount == null) {
      throw new IllegalArgumentException("Money amount must not be null");
    }
    if (currency == null || currency.isBlank()) {
      throw new IllegalArgumentException("Money currency must not be blank");
    }
    amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
  }

  public static Money etb(BigDecimal amount) {
    return new Money(amount, "ETB");
  }

  public static Money etb(String amount) {
    return etb(new BigDecimal(amount));
  }

  public static Money zero(String currency) {
    return new Money(BigDecimal.ZERO, currency);
  }

  public Money add(Money other) {
    requireSameCurrency(other);
    return new Money(amount.add(other.amount), currency);
  }

  public Money subtract(Money other) {
    requireSameCurrency(other);
    return new Money(amount.subtract(other.amount), currency);
  }

  public boolean isPositive() {
    return amount.signum() > 0;
  }

  public boolean isZero() {
    return amount.signum() == 0;
  }

  private void requireSameCurrency(Money other) {
    if (!currency.equals(other.currency)) {
      throw new IllegalArgumentException(
          "Cannot combine %s with %s".formatted(currency, other.currency));
    }
  }
}
