package io.github.piotrkaczmarski.tradearena.marketdata;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
public class TickPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(TickPublisher.class);

    private final InstrumentPrices instrumentPrices;
    private final KafkaTemplate<String, PriceTick> kafkaTemplate;

    private final Counter failedSends;

    private final String pricesTopic;

    public TickPublisher(InstrumentPrices instrumentPrices,
                         KafkaTemplate<String, PriceTick> kafkaTemplate,
                         MeterRegistry meterRegistry,
                         @Value("${tradearena.kafka.topic.prices}") String pricesTopic) {
        this.instrumentPrices = instrumentPrices;
        this.kafkaTemplate = kafkaTemplate;
        this.failedSends = Counter.builder("tradearena.prices.send.failed")
                .description("Number of failed kafka tick sends")
                .tag("topic", pricesTopic)
                .register(meterRegistry);
        this.pricesTopic = pricesTopic;
    }

    @Scheduled(fixedRateString = "${tradearena.simulator.tick-interval}")
    public void publishTicks() {
        List<PriceTick> ticks = instrumentPrices.tick();

        for (PriceTick tick : ticks) {
            try {
                LOGGER.debug("Publishing tick for instrument: {} with price: {} at timestamp: {}", tick.instrument(), tick.price(), tick.timestamp());
                CompletableFuture<SendResult<String, PriceTick>> sendFuture = kafkaTemplate.send(
                    pricesTopic,
                    tick.instrument(),
                    tick);

                sendFuture.whenComplete((result, ex) -> {
                    if (ex != null) {
                        LOGGER.error("Error occurred while sending tick for instrument: {}", tick.instrument(), ex);
                        failedSends.increment();
                    } else {
                        LOGGER.debug("Tick sent successfully for instrument: {}", tick.instrument());
                    }
                });
            } catch (Exception e) {
                LOGGER.error("Error occurred while publishing tick for instrument: {}", tick.instrument(), e);
                failedSends.increment();
            }
        }
    }
}
