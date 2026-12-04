package org.las.cadastre.api;

import java.util.List;
import java.util.UUID;

public record ParcelMerged(List<UUID> parentIds, UUID childId, UUID transactionId) {}
