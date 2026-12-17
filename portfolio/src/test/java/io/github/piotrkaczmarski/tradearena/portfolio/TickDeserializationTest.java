package io.github.piotrkaczmarski.tradearena.portfolio;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TickDeserializationTest {

    @Test
    void ignoresTypeHeaderAndUsesDefaultType() throws IOException {
        try (JacksonJsonDeserializer<PriceTick> deserializer =
                 new JacksonJsonDeserializer<>();
            InputStream input = getClass().getResourceAsStream("/golden/price-tick-v1.json")) {

            deserializer.configure(
                Map.of(
                    "spring.json.value.default.type", PriceTick.class.getName(),
                    "spring.json.use.type.headers", false
                ),
                false
            );

            Headers headers = new RecordHeaders()
                .add("__TypeId__", "com.example.BogusType".getBytes(StandardCharsets.UTF_8));

            assertNotNull(input, "Golden JSON fixture must exist");
            byte[] data = input.readAllBytes();

            PriceTick expected = new PriceTick(
                "GAMZ",
                new BigDecimal("101.25"),
                Instant.parse("2023-06-01T12:00:00Z")
            );

            PriceTick actual = deserializer.deserialize("test-topic", headers, data);

            assertNotNull(actual);
            assertEquals(expected, actual);
        }
    }
}
