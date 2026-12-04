package org.las.registry.application;

import java.util.List;
import org.las.registry.domain.Rrr;
import org.las.registry.domain.RrrParty;

/** Every version of every right and holder link on a holding — current and closed. */
public record RegistryHistory(List<Rrr> rrrs, List<RrrParty> rrrParties) {}
