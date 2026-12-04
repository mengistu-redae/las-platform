package org.las.cadastre.api;

import java.util.UUID;

public record ParcelCreated(UUID parcelId, String localParcelNo, String kebeleCode) {}
