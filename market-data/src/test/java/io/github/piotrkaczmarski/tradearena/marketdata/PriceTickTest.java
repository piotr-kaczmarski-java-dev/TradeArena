package io.github.piotrkaczmarski.tradearena.marketdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;

import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class PriceTickTest {

    private static final Instant FIXED = Instant.parse("2026-11-14T10:11:00Z");

    @Test
    void ticksWithSamePriceAndDifferentScaleAreEqual() {
        PriceTick tick1 = new PriceTick(
                "NWRB",
                new BigDecimal("100.0"),
                FIXED);

        PriceTick tick2 = new PriceTick(
                "NWRB",
                new BigDecimal("100.00"),
                FIXED);

        assertEquals(tick1, tick2);
    }

    @Test
    void rejectsNullInstrument() {
        Exception ex = assertThrows(NullPointerException.class, () -> new PriceTick(
                null,
                new BigDecimal("100.0"),
                FIXED));

        assertThat(ex).hasMessageContaining("instrument");
    }

    @Test
    void rejectsNullPrice() {
        Exception ex = assertThrows(NullPointerException.class, () -> new PriceTick(
                "NWRB",
                null,
                FIXED));

        assertThat(ex).hasMessageContaining("price");
    }

    @Test
    void rejectsNullTimestamp() {
        Exception ex = assertThrows(NullPointerException.class, () -> new PriceTick(
                "NWRB",
                new BigDecimal("100.0"),
                null));

        assertThat(ex).hasMessageContaining("timestamp");
    }

    @Test
    void rejectsZeroPrice() {
        assertThrows(IllegalArgumentException.class, () -> new PriceTick(
                "NWRB",
                new BigDecimal("0.00"),
                FIXED));
    }

    @Test
    void rejectsNegativePrice() {
        assertThrows(IllegalArgumentException.class, () -> new PriceTick(
                "NWRB",
                new BigDecimal("-0.01"),
                FIXED));
    }

    @Test
    void normalisesScaleZero() {
        PriceTick tick = new PriceTick(
                "NWRB",
                new BigDecimal("100"),
                FIXED);

        // Deliberately using assertEquals, it checks for scale so it will detect the
        // difference
        assertEquals(new BigDecimal("100.00"), tick.price());
    }

    @Test
    void acceptsExtraTrailingZeros() {
        PriceTick tick = new PriceTick(
                "NWRB",
                new BigDecimal("100.0000"),
                FIXED);

        assertEquals(new BigDecimal("100.00"), tick.price());
    }

    @Test
    void rejectsPriceWithMoreThanTwoDecimals() {
        Exception ex = assertThrows(IllegalArgumentException.class, () -> new PriceTick(
                "NWRB",
                new BigDecimal("100.001"),
                FIXED));

        assertThat(ex).hasMessageContaining("price");
    }

    @Test
    void rejectsBlankInstrument() {
        Exception ex = assertThrows(IllegalArgumentException.class, () -> new PriceTick(
                "   ",
                new BigDecimal("100.00"),
                FIXED));

        assertThat(ex).hasMessageContaining("instrument");
    }

    @Test
    void goldenJsonAccepted() throws Exception {
        byte[] json;
        try (InputStream in = getClass().getResourceAsStream("/golden/price-tick-v1.json")) {
            json = in.readAllBytes();
        }

        try (var deserializer = getDeserializer()) {
            PriceTick tick = deserializer.deserialize("test", json);

            assertEquals("GAMZ", tick.instrument());
            assertEquals(new BigDecimal("101.25"), tick.price());
            assertEquals(Instant.parse("2023-06-01T12:00:00Z"), tick.timestamp());
            assertEquals(1, tick.schemaVersion());
        }
    }

    @Test
    void goldJsonWithExtraFieldsAccepted() throws Exception {
        byte[] json;
        try (InputStream in = getClass().getResourceAsStream("/golden/price-tick-v1-extra-fields.json")) {
            json = in.readAllBytes();
        }

        try (var deserializer = getDeserializer()) {
            PriceTick tick = deserializer.deserialize("test", json);

            assertEquals("GAMZ", tick.instrument());
            assertEquals(new BigDecimal("101.25"), tick.price());
            assertEquals(Instant.parse("2023-06-01T12:00:00Z"), tick.timestamp());
            assertEquals(1, tick.schemaVersion());
        }
    }

    @Test
    void rejectsJsonWithMissingFields() throws Exception {
        byte[] json;
        try (InputStream in = getClass().getResourceAsStream("/golden/price-tick-v1-missing-field-price.json")) {
            json = in.readAllBytes();
        }

        try (var deserializer = getDeserializer()) {
            SerializationException ex = assertThrows(SerializationException.class,
                () -> deserializer.deserialize("test", json));

            Throwable rootCause = rootCause(ex);
            assertInstanceOf(NullPointerException.class, rootCause);
            assertThat(rootCause).hasMessageContaining("price");
        }
    }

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

    private static Throwable rootCause(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root;
    }

    private JsonMapper getDeserializationMapper() {
        return JsonMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true)
            .build();
    }

    private JacksonJsonDeserializer<PriceTick> getDeserializer() {
        return new JacksonJsonDeserializer<>(PriceTick.class, getDeserializationMapper());
    }

    private JacksonJsonSerializer<PriceTick> getPriceTickSerializer() {
        return new JacksonJsonSerializer<>();
    }
}
