package org.las.cadastre.web;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ParcelResponse(
    UUID id,
    String nationalParcelId,
    String localParcelNo,
    String displayAlias,
    List<String> legacyParcelNos,
    String kebeleCode,
    JsonNode geometry,
    BigDecimal areaM2,
    String accuracyClass,
    UUID surveySourceId,
    UUID surveyorId,
    LocalDate surveyDate,
    String landUse,
    String lifecycleStatus,
    String origin,
    int version) {}
