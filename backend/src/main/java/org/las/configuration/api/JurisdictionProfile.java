package org.las.configuration.api;

import java.util.List;

/**
 * The jurisdiction profile for this deployment, loaded from the {@code jurisdiction.yaml} of the
 * town folder under {@code deployments/} (Section 13.1 of docs/system-design.md). Town-specific
 * values live only in that file; this type carries them, generically, into the running system.
 */
public record JurisdictionProfile(
    String code,
    String nameEn,
    String nameTi,
    String region,
    String zone,
    String publicBaseUrl,
    String crs,
    String timezone,
    String defaultCalendar,
    List<String> languages,
    String currency,
    String logoAsset) {}
