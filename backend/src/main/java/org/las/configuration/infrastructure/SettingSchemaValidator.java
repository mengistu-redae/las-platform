package org.las.configuration.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Validates a proposed setting value against its definition's JSON Schema (Section 4.1). */
@Component
public class SettingSchemaValidator {

  private final ObjectMapper mapper = new ObjectMapper();
  private final JsonSchemaFactory factory =
      JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);

  public void validate(String jsonSchema, String valueJson) {
    try {
      JsonSchema schema = factory.getSchema(mapper.readTree(jsonSchema));
      JsonNode value = mapper.readTree(valueJson);
      Set<ValidationMessage> errors = schema.validate(value);
      if (!errors.isEmpty()) {
        throw new SettingValidationException(errors.toString());
      }
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      throw new SettingValidationException("Invalid JSON: " + e.getMessage());
    }
  }
}
