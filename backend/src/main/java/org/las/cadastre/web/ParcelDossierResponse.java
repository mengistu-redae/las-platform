package org.las.cadastre.web;

import java.util.List;

public record ParcelDossierResponse(
    ParcelResponse current,
    List<ParcelResponse> previousBoundaries,
    List<LineageStepResponse> lineage) {}
