package org.las.cadastre.api;

import java.util.List;
import java.util.UUID;

public record ParcelSplit(UUID parentId, List<UUID> childIds, UUID transactionId) {}
