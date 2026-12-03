package org.las.configuration.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Gates a method behind a {@code cfg.feature} switch. Throws {@link FeatureDisabledException} (403
 * {@code FEATURE_DISABLED}) when the named feature is off for the global scope (Section 4.1: "A
 * disabled feature ... returns 403 FEATURE_DISABLED from its endpoints").
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RequiresFeature {
  String value();
}
