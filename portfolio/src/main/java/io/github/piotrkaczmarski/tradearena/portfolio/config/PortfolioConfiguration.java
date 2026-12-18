package io.github.piotrkaczmarski.tradearena.portfolio.config;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;

@Configuration
public class PortfolioConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(PortfolioConfiguration.class);

    @Bean
    public DefaultErrorHandler defaultErrorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, exception) -> {
                    LOGGER.error("Error occurred while processing record from topic: {}, partition: {}, offset: {}. Sending to DLT.", record.topic(), record.partition(), record.offset(), exception);

                    String topic = record.topic() + "-dlt";
                    return new TopicPartition(topic, record.partition());
                }
        );

        return new DefaultErrorHandler(recoverer);
    }
}
