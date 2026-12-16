package io.github.piotrkaczmarski.tradearena.marketdata;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TickPublisherTest {

    private static final String TEST_TOPIC = "test-topic";

    @Mock
    private KafkaTemplate<String, PriceTick> mockKafkaTemplate;

    @Mock
    private InstrumentPrices mockInstrumentPrices;

    private SimpleMeterRegistry meterRegistry;

    private TickPublisher tickPublisher;


    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();

        tickPublisher = new TickPublisher(
            mockInstrumentPrices,
            mockKafkaTemplate,
            meterRegistry,
            TEST_TOPIC
        );
    }

    @Test
    void publishesTicksToKafkaWithCorrectKeys() {

        PriceTick testTick = new PriceTick("TEST_INSTRUMENT", new BigDecimal("100.0"), Instant.now());
        PriceTick testTick2 = new PriceTick("TEST_INSTRUMENT_2", new BigDecimal("200.0"), Instant.now());

        when(mockKafkaTemplate.send(any(String.class), any(String.class), any(PriceTick.class))).thenReturn(
            CompletableFuture.completedFuture(null)
        );

        when(mockInstrumentPrices.tick()).thenReturn(List.of(testTick, testTick2));

        tickPublisher.publishTicks();

        verify(mockKafkaTemplate, times(1)).send(TEST_TOPIC, testTick.instrument(), testTick);
        verify(mockKafkaTemplate, times(1)).send(TEST_TOPIC, testTick2.instrument(), testTick2);
    }


    @Test
    void failedSendIncrementsCounter() {
        PriceTick testTick = new PriceTick("TEST_INSTRUMENT", new BigDecimal("100.0"), Instant.now());

        CompletableFuture<SendResult<String, PriceTick>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Simulated send failure"));

        when(mockKafkaTemplate.send(any(), any(), any())).thenReturn(failedFuture);

        when(mockInstrumentPrices.tick()).thenReturn(List.of(testTick));

        tickPublisher.publishTicks();

        assertEquals(1.0, meterRegistry.counter("tradearena.prices.send.failed", "topic", TEST_TOPIC).count());
    }


    @Test
    void successfulSendDoesNotIncrementCounter() {
        PriceTick testTick = new PriceTick("TEST_INSTRUMENT", new BigDecimal("100.0"), Instant.now());

        CompletableFuture<SendResult<String, PriceTick>> successfulFuture = new CompletableFuture<>();
        successfulFuture.complete(null);

        when(mockKafkaTemplate.send(any(), any(), any())).thenReturn(successfulFuture);

        when(mockInstrumentPrices.tick()).thenReturn(List.of(testTick));

        tickPublisher.publishTicks();

        assertEquals(0.0, meterRegistry.counter("tradearena.prices.send.failed", "topic", TEST_TOPIC).count());
    }
}
