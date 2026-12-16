package io.github.piotrkaczmarski.tradearena.marketdata;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class PriceTickTest {

    @Test
    void acceptsSerializedJsonAgainstGolden() throws Exception {
        PriceTick tick = new PriceTick(
                "GAMZ",
                new BigDecimal("101.25"),
                Instant.parse("2023-06-01T12:00:00Z"));

        ObjectMapper mapper = getDeserializationMapper();

        JsonNode serializedTree;
        try (var serializer = getPriceTickSerializer()) {
            byte[] json = serializer.serialize("test", tick);

            serializedTree = mapper.readTree(json);
        }

        try (InputStream in = getClass().getResourceAsStream("/golden/price-tick-v1.json")) {
            byte[] goldenJson = in.readAllBytes();

            JsonNode goldenJsonTree = mapper.readTree(goldenJson);

            assertEquals(goldenJsonTree, serializedTree);
        }
    }

    // --- helpers ---

    private JsonMapper getDeserializationMapper() {
        return JsonMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true)
            .build();
    }

    private JacksonJsonSerializer<PriceTick> getPriceTickSerializer() {
        return new JacksonJsonSerializer<>();
    }
}
