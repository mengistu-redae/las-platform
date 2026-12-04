package org.las.configuration.infrastructure;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.las.configuration.api.JurisdictionProfile;
import org.las.configuration.api.JurisdictionReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

/**
 * Reads the jurisdiction profile from the path named by {@code LAS_JURISDICTION_PROFILE_PATH} (the
 * deployment's {@code jurisdiction.yaml}, Section 13.1 of docs/system-design.md).
 *
 * <p>Loaded once and cached: the profile is deployment configuration fixed at startup, not a
 * setting an admin changes at runtime through the two-person-confirm flow.
 */
@Component
public class JurisdictionProfileLoader implements JurisdictionReader {

  private final String profilePath;
  private final AtomicReference<Optional<JurisdictionProfile>> cache = new AtomicReference<>();

  public JurisdictionProfileLoader(@Value("${las.jurisdiction.profile-path:}") String profilePath) {
    this.profilePath = profilePath;
  }

  @Override
  public Optional<JurisdictionProfile> current() {
    Optional<JurisdictionProfile> cached = cache.get();
    if (cached != null) {
      return cached;
    }
    Optional<JurisdictionProfile> loaded = load();
    cache.set(loaded);
    return loaded;
  }

  private Optional<JurisdictionProfile> load() {
    if (profilePath == null || profilePath.isBlank()) {
      return Optional.empty();
    }
    Path path = Path.of(profilePath);
    if (!Files.isReadable(path)) {
      return Optional.empty();
    }
    try (var in = Files.newInputStream(path)) {
      Map<String, Object> root = new Yaml().load(in);
      @SuppressWarnings("unchecked")
      Map<String, Object> jurisdiction = (Map<String, Object>) root.get("jurisdiction");
      @SuppressWarnings("unchecked")
      Map<String, Object> name = (Map<String, Object>) jurisdiction.get("name");
      @SuppressWarnings("unchecked")
      List<String> languages = (List<String>) jurisdiction.get("languages");

      return Optional.of(
          new JurisdictionProfile(
              (String) jurisdiction.get("code"),
              (String) name.get("en"),
              (String) name.get("ti"),
              (String) jurisdiction.get("region"),
              (String) jurisdiction.get("zone"),
              (String) jurisdiction.get("publicBaseUrl"),
              (String) jurisdiction.get("crs"),
              (String) jurisdiction.get("timezone"),
              (String) jurisdiction.get("defaultCalendar"),
              languages,
              (String) jurisdiction.get("currency"),
              (String) jurisdiction.get("logoAsset")));
    } catch (IOException e) {
      throw new IllegalStateException("Could not read jurisdiction profile at " + path, e);
    }
  }
}
