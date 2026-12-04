package org.las.registry.application;

import java.util.List;
import org.las.registry.domain.Rrr;
import org.las.registry.domain.RrrParty;

public record RrrDetail(Rrr rrr, List<RrrParty> holders) {}
