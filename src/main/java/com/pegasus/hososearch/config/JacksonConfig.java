package com.pegasus.hososearch.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer bsonJacksonCustomizer() {
        return builder -> builder
                .serializerByType(ObjectId.class, new JsonSerializer<ObjectId>() {
                    @Override
                    public void serialize(ObjectId value, JsonGenerator gen, SerializerProvider serializers)
                            throws IOException {
                        gen.writeString(value.toHexString());
                    }
                })
                .serializerByType(Decimal128.class, new JsonSerializer<Decimal128>() {
                    @Override
                    public void serialize(Decimal128 value, JsonGenerator gen, SerializerProvider serializers)
                            throws IOException {
                        gen.writeNumber(value.bigDecimalValue());
                    }
                });
    }
}
