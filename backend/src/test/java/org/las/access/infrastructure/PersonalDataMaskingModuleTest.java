package org.las.access.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.las.access.api.PersonalDataLevelResolver;
import org.las.shared.api.PersonalData;
import org.las.shared.api.PersonalDataLevel;

/** Covers M3's AC: "ID numbers and contacts are masked for Masked-level roles." */
class PersonalDataMaskingModuleTest {

  public record TestDto(
      String id,
      @PersonalData(PersonalDataLevel.MASKED) String name,
      @PersonalData(PersonalDataLevel.FULL) String idNumber) {}

  private final TestDto dto = new TestDto(UUID.randomUUID().toString(), "Abebe Kebede", "ID-12345");

  @Test
  void fullLevelViewerSeesEverything() throws Exception {
    String json = serializeAs(PersonalDataLevel.FULL);

    assertThat(json).contains("\"name\":\"Abebe Kebede\"");
    assertThat(json).contains("\"idNumber\":\"ID-12345\"");
  }

  @Test
  void maskedLevelViewerSeesNameButNotIdNumber() throws Exception {
    String json = serializeAs(PersonalDataLevel.MASKED);

    assertThat(json).contains("\"name\":\"Abebe Kebede\"");
    assertThat(json).contains("\"idNumber\":null");
  }

  @Test
  void noneLevelViewerSeesNeitherNameNorIdNumber() throws Exception {
    String json = serializeAs(PersonalDataLevel.NONE);

    assertThat(json).contains("\"name\":null");
    assertThat(json).contains("\"idNumber\":null");
  }

  private String serializeAs(PersonalDataLevel level) throws Exception {
    PersonalDataLevelResolver resolver = userId -> level;
    ObjectMapper mapper =
        new ObjectMapper().registerModule(new PersonalDataMaskingModule(resolver));
    return mapper.writeValueAsString(dto);
  }
}
