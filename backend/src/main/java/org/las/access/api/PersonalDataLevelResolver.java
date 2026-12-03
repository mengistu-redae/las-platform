package org.las.access.api;

import org.las.shared.api.PersonalDataLevel;

/**
 * Resolves the current viewer's personal-data level (Section 8.1: "the highest level among the
 * user's active roles ... applies"). Simplified for now to a global resolution across all of the
 * user's active roles; per-scope resolution (e.g. "for that parcel's scope") is deferred until a
 * scoped entity like parcels exists (M4+).
 */
public interface PersonalDataLevelResolver {

  PersonalDataLevel resolve(String userId);
}
