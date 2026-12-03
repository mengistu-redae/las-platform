package org.las.configuration.infrastructure;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.las.configuration.api.FeatureDisabledException;
import org.las.configuration.api.RequiresFeature;
import org.las.configuration.application.FeatureGate;

/** Covers M2's AC: "a disabled module returns FEATURE_DISABLED". */
class FeatureGateAspectTest {

  @RequiresFeature("module.adjudication")
  private void protectedMethod() {}

  @Test
  void throwsFeatureDisabledWhenTheFeatureIsOff() throws NoSuchMethodException {
    FeatureGate gate = mock(FeatureGate.class);
    when(gate.isEnabled("module.adjudication")).thenReturn(false);
    FeatureGateAspect aspect = new FeatureGateAspect(gate);
    RequiresFeature annotation =
        getClass().getDeclaredMethod("protectedMethod").getAnnotation(RequiresFeature.class);

    assertThatThrownBy(() -> aspect.checkFeature(annotation))
        .isInstanceOf(FeatureDisabledException.class)
        .extracting(e -> ((FeatureDisabledException) e).errorCode())
        .isEqualTo("FEATURE_DISABLED");
  }

  @Test
  void allowsTheCallWhenTheFeatureIsOn() throws NoSuchMethodException {
    FeatureGate gate = mock(FeatureGate.class);
    when(gate.isEnabled("module.adjudication")).thenReturn(true);
    FeatureGateAspect aspect = new FeatureGateAspect(gate);
    RequiresFeature annotation =
        getClass().getDeclaredMethod("protectedMethod").getAnnotation(RequiresFeature.class);

    assertThatCode(() -> aspect.checkFeature(annotation)).doesNotThrowAnyException();
  }
}
