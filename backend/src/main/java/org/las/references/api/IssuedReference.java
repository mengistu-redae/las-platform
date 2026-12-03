package org.las.references.api;

import java.util.UUID;

public record IssuedReference(UUID id, String refNo, String qrToken) {}
