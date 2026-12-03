package org.las.shared.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a DTO field as personal data requiring at least the given level to see (Section 8.1 of
 * docs/system-design.md: "DTO fields carry a @PersonalData(level) annotation, and one serializer
 * blanks every field above the user's level"). The serializer substitutes {@code null} when the
 * current viewer's resolved level doesn't meet {@link #value()}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface PersonalData {
  PersonalDataLevel value();
}
