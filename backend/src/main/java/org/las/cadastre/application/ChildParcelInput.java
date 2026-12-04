package org.las.cadastre.application;

import java.time.LocalDate;
import java.util.UUID;

/** One child parcel's attributes for a subdivide/consolidate call. */
public record ChildParcelInput(
    String kebeleCode,
    String geoJson,
    String accuracyClass,
    String landUse,
    String nationalParcelId,
    UUID surveyorId,
    UUID surveySourceId,
    LocalDate surveyDate) {}
