package org.las.registry.application;

import java.util.UUID;

/** One holder's share of a right being registered or updated. */
public record HolderInput(UUID partyId, String role, int shareNum, int shareDen) {}
