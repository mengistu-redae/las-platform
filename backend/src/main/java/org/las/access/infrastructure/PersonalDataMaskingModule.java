package org.las.access.infrastructure;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import java.util.List;
import org.las.access.api.PersonalDataLevelResolver;
import org.las.shared.api.CurrentUser;
import org.las.shared.api.PersonalData;
import org.las.shared.api.PersonalDataLevel;
import org.springframework.stereotype.Component;

/**
 * Blanks every {@code @PersonalData}-annotated field the current viewer's resolved level doesn't
 * meet (Section 8.1 of docs/system-design.md). Registered as a Jackson module so it applies to
 * every DTO, not just ones in a particular module.
 */
@Component
public class PersonalDataMaskingModule extends SimpleModule {

  public PersonalDataMaskingModule(PersonalDataLevelResolver levelResolver) {
    setSerializerModifier(
        new BeanSerializerModifier() {
          @Override
          public List<BeanPropertyWriter> changeProperties(
              SerializationConfig config,
              BeanDescription beanDesc,
              List<BeanPropertyWriter> beanProperties) {
            for (int i = 0; i < beanProperties.size(); i++) {
              BeanPropertyWriter writer = beanProperties.get(i);
              PersonalData annotation = writer.getAnnotation(PersonalData.class);
              if (annotation != null) {
                beanProperties.set(i, maskingWriter(writer, annotation.value(), levelResolver));
              }
            }
            return beanProperties;
          }
        });
  }

  private static BeanPropertyWriter maskingWriter(
      BeanPropertyWriter writer,
      PersonalDataLevel required,
      PersonalDataLevelResolver levelResolver) {
    JsonSerializer<Object> delegate = (JsonSerializer<Object>) writer.getSerializer();
    writer.assignSerializer(
        new JsonSerializer<>() {
          @Override
          public void serialize(
              Object value,
              com.fasterxml.jackson.core.JsonGenerator gen,
              com.fasterxml.jackson.databind.SerializerProvider provider)
              throws java.io.IOException {
            PersonalDataLevel viewerLevel = levelResolver.resolve(CurrentUser.id());
            if (viewerLevel.compareTo(required) >= 0) {
              if (delegate != null) {
                delegate.serialize(value, gen, provider);
              } else {
                provider.defaultSerializeValue(value, gen);
              }
            } else {
              gen.writeNull();
            }
          }
        });
    return writer;
  }
}
