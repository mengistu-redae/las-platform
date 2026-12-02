package org.las.configuration.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

class JurisdictionProfileLoaderTest {

  @Test
  void loadsProfileFromYamlFile() throws URISyntaxException {
    JurisdictionProfileLoader loader = new JurisdictionProfileLoader(fixturePath());

    JurisdictionProfile profile = loader.load().orElseThrow();

    assertThat(profile.code()).isEqualTo("ZZZ");
    assertThat(profile.nameEn()).isEqualTo("Test Town");
    assertThat(profile.languages()).containsExactly("ti", "en");
    assertThat(profile.currency()).isEqualTo("ETB");
  }

  @Test
  void returnsEmptyWhenPathIsNotConfigured() {
    JurisdictionProfileLoader loader = new JurisdictionProfileLoader("");

    assertThat(loader.load()).isEmpty();
  }

  @Test
  void returnsEmptyWhenFileDoesNotExist() {
    JurisdictionProfileLoader loader = new JurisdictionProfileLoader("/no/such/file.yaml");

    assertThat(loader.load()).isEmpty();
  }

  private String fixturePath() throws URISyntaxException {
    Path path =
        Paths.get(
            getClass().getClassLoader().getResource("jurisdiction/test-jurisdiction.yaml").toURI());
    return path.toString();
  }
}
