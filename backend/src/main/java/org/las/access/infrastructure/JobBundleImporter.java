package org.las.access.infrastructure;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.las.access.domain.Bundle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads the deployment's job bundles from {@code config-package/job-bundles.yaml} into {@code
 * iam.bundle}/{@code iam.bundle_role} at startup (Section 13.1: job bundles are per-town deployment
 * data, not product seed). A plain file for M2 — the signed, checksummed config-package import of
 * Section 4.1 is deferred to whichever later milestone needs it for fees/templates too.
 */
@Component
public class JobBundleImporter implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(JobBundleImporter.class);

  private final BundleRepository bundles;
  private final String configPackagePath;

  public JobBundleImporter(
      BundleRepository bundles, @Value("${las.config-package-path:}") String configPackagePath) {
    this.bundles = bundles;
    this.configPackagePath = configPackagePath;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (configPackagePath == null || configPackagePath.isBlank()) {
      log.info("No config-package path configured; skipping job-bundle import");
      return;
    }
    Path file = Path.of(configPackagePath, "job-bundles.yaml");
    if (!Files.isReadable(file)) {
      log.info("No job-bundles.yaml at {}; skipping job-bundle import", file);
      return;
    }

    try (var in = Files.newInputStream(file)) {
      Map<String, Object> root = new Yaml().load(in);
      @SuppressWarnings("unchecked")
      List<Map<String, Object>> bundleList = (List<Map<String, Object>>) root.get("bundles");

      int imported = 0;
      for (Map<String, Object> entry : bundleList) {
        String jobTitle = (String) entry.get("jobTitle");
        String code = toBundleCode(jobTitle);
        if (bundles.existsById(code)) {
          continue;
        }
        String scope = (String) entry.get("defaultScope");
        @SuppressWarnings("unchecked")
        List<String> roleCodes = (List<String>) entry.get("roles");

        Bundle bundle = new Bundle(code, jobTitle, scope);
        roleCodes.forEach(bundle::addRole);
        bundles.save(bundle);
        imported++;
      }
      log.info("Imported {} job bundle(s) from {}", imported, file);
    } catch (IOException e) {
      throw new IllegalStateException("Could not read job bundles at " + file, e);
    }
  }

  private static String toBundleCode(String jobTitle) {
    return jobTitle.toUpperCase().replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
  }
}
