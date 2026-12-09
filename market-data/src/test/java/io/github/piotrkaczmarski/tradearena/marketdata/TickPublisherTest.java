package io.github.piotrkaczmarski.tradearena.marketdata;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class TickPublisherTest {

    private static final String TEST_TOPIC = "test-topic";

    @Test
    void publishesTicksToKafkaWithCorrectKeys() {
        KafkaTemplate<String, PriceTick> mockKafkaTemplate = mock(KafkaTemplate.class);

        PriceTick testTick = new PriceTick("TEST_INSTRUMENT", new java.math.BigDecimal("100.0"), java.time.Instant.now());
        PriceTick testTick2 = new PriceTick("TEST_INSTRUMENT_2", new java.math.BigDecimal("200.0"), java.time.Instant.now());

        when(mockKafkaTemplate.send(TEST_TOPIC, testTick.instrument(), testTick)).thenReturn(
            CompletableFuture.completedFuture(null)
        );

        InstrumentPrices mockInstrumentPrices = mock(InstrumentPrices.class);
        when(mockInstrumentPrices.tick()).thenReturn(List.of(testTick, testTick2));

        TickPublisher tickPublisher = new TickPublisher(
            mockInstrumentPrices,
            mockKafkaTemplate,
            mock(MeterRegistry.class),
            TEST_TOPIC
        );

        tickPublisher.publishTicks();

        verify(mockKafkaTemplate, times(1)).send(TEST_TOPIC, testTick.instrument(), testTick);
        verify(mockKafkaTemplate, times(1)).send(TEST_TOPIC, testTick2.instrument(), testTick2);
    }


    @Test
    void failedSendIncrementsCounter() {
        KafkaTemplate<String, PriceTick> mockKafkaTemplate = mock(KafkaTemplate.class);

        PriceTick testTick = new PriceTick("TEST_INSTRUMENT", new BigDecimal("100.0"), Instant.now());

        CompletableFuture<SendResult<String, PriceTick>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Simulated send failure"));

        when(mockKafkaTemplate.send(any(), any(), any())).thenReturn(failedFuture);

        InstrumentPrices mockInstrumentPrices = mock(InstrumentPrices.class);
        when(mockInstrumentPrices.tick()).thenReturn(List.of(testTick));

        MeterRegistry meterRegistry = new SimpleMeterRegistry();

        TickPublisher tickPublisher = new TickPublisher(
            mockInstrumentPrices,
            mockKafkaTemplate,
            meterRegistry,
            TEST_TOPIC
        );

        tickPublisher.publishTicks();

        assertEquals(1.0, meterRegistry.counter("tradearena.prices.send.failed", "topic", TEST_TOPIC).count());
    }


    @Test
    void successfulSendDoesNotIncrementCounter() {
        KafkaTemplate<String, PriceTick> mockKafkaTemplate = mock(KafkaTemplate.class);

        PriceTick testTick = new PriceTick("TEST_INSTRUMENT", new java.math.BigDecimal("100.0"), java.time.Instant.now());

        CompletableFuture<SendResult<String, PriceTick>> successfulFuture = new CompletableFuture<>();
        successfulFuture.complete(null);

        when(mockKafkaTemplate.send(any(), any(), any())).thenReturn(successfulFuture);

        InstrumentPrices mockInstrumentPrices = mock(InstrumentPrices.class);
        when(mockInstrumentPrices.tick()).thenReturn(List.of(testTick));

        MeterRegistry meterRegistry = new SimpleMeterRegistry();

        TickPublisher tickPublisher = new TickPublisher(
            mockInstrumentPrices,
            mockKafkaTemplate,
            meterRegistry,
            TEST_TOPIC
        );

        tickPublisher.publishTicks();

        assertEquals(0.0, meterRegistry.counter("tradearena.prices.send.failed", "topic", TEST_TOPIC).count());
    }
}
