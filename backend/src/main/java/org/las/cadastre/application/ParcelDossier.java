package org.las.cadastre.application;

import java.util.List;
import org.las.cadastre.domain.ParcelLineage;
import org.las.cadastre.domain.SpatialUnit;

/**
 * Section 5.5's parcel dossier, parcel-side sections only — holders, rights and transactions are
 * added once the {@code registry}/{@code transactions} modules exist (M5/M6).
 */
public record ParcelDossier(
    SpatialUnit current, List<SpatialUnit> previousBoundaries, List<ParcelLineage> lineage) {}
