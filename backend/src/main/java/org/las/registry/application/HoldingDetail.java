package org.las.registry.application;

import java.util.List;
import java.util.UUID;
import org.las.registry.domain.BaUnit;

public record HoldingDetail(BaUnit baUnit, List<UUID> spatialUnitIds, List<RrrDetail> rights) {}
