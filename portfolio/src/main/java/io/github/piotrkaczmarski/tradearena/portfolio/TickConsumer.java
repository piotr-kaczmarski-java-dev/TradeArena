package io.github.piotrkaczmarski.tradearena.portfolio;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;


@Component
public class TickConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(TickConsumer.class);

    @KafkaListener(
        topics = "${tradearena.kafka.topic.prices}",
        id = "price-listener",
        idIsGroup = false)
    public void consumeTick(
        ConsumerRecord<String, PriceTick> record,
        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
        @Header(KafkaHeaders.OFFSET) long offset) {
        LOGGER.info("Received tick for instrument: {} with price: {} at timestamp: {} from topic: {}, partition: {}, offset: {}",
                record.value().instrument(), record.value().price(), record.value().timestamp(), topic, partition, offset);
    }
}
