package io.github.piotrkaczmarski.tradearena.portfolio;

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

    @KafkaListener(topics = "${tradearena.kafka.topic.prices}")
    public void consumeTick(
        ConsumerRecord<String, String> record,
        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
        @Header(KafkaHeaders.OFFSET) long offset) {
        LOGGER.info("Received tick for instrument: {} with price: {} at timestamp: {} from partition: {} on topic: {} at offset: {}",
            record.key(), record.value(), record.timestamp(), partition, topic, offset);
    }
}
