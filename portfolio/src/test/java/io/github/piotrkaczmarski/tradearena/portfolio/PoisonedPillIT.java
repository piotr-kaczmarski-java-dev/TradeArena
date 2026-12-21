package io.github.piotrkaczmarski.tradearena.portfolio;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
class PoisonedPillIT {

    @Container
    @ServiceConnection
    static KafkaContainer kafkaContainer = new KafkaContainer("apache/kafka:4.1.0")
        .withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");

    @Autowired
    private KafkaListenerEndpointRegistry registry;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @BeforeAll
    static void beforeAll() throws Exception {
        try (Admin admin = Admin.create(Map.of(
            AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers()))) {
            admin.createTopics(
                List.of(
                    new NewTopic("prices", 3, (short) 1),
                    new NewTopic("prices-dlt", 3, (short) 1)
                )).all().get(30, TimeUnit.SECONDS);
        }
    }

    @BeforeEach
    void beforeEach() {
        MessageListenerContainer listener = registry.getListenerContainer("price-listener");
        assertThat(listener)
            .as("No @KafkaListener with id 'price-listener'")
            .isNotNull();

        await()
            .atMost(Duration.ofSeconds(30))
            .untilAsserted(() -> {
                assertThat(listener.getAssignedPartitions()).hasSize(3);
            });
    }

    @Test
    void poisonPillGoesToDltAndNextTickIsConsumed() throws ExecutionException, InterruptedException {
        // The Poison Pill:
        SendResult<String, Object> poisonedSend = kafkaTemplate.send("prices", "GAMZ", "Not a json message".getBytes(StandardCharsets.UTF_8)).get();

        try (Consumer<String, byte[]> consumer = new KafkaConsumer<>(Map.of(
            "bootstrap.servers", kafkaContainer.getBootstrapServers(),
            "group.id", "portfolio-test",
            "key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer",
            "value.deserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer",
            "auto.offset.reset", "earliest"
        ))) {
            consumer.subscribe(List.of("prices-dlt"));

            List<ConsumerRecord<String, byte[]>> records = new ArrayList<>();

            // We wait to see the record in the DLT topic.
            await()
                .atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> {
                    var inRecords = consumer.poll(Duration.ofSeconds(1));
                    inRecords.forEach(records::add);

                    assertThat(records).hasSize(1);
                });

            // Verify the retrieved record from the DLT topic, to make sure it is the same as the poisoned pill we sent to the original topic.
            var record = records.get(0);
            assertThat(record.key()).isEqualTo("GAMZ");
            assertThat(record.value()).isEqualTo("Not a json message".getBytes(StandardCharsets.UTF_8));

            byte[] value = record.headers().lastHeader(KafkaHeaders.DLT_ORIGINAL_OFFSET).value();
            ByteBuffer buffer = ByteBuffer.wrap(value);
            long offset = buffer.getLong();
            assertThat(offset).isEqualTo(poisonedSend.getRecordMetadata().offset());

            // Then we send a valid tick and check that it is consumed successfully.
            PriceTick validTick = new PriceTick(
                "GAMZ",
                new BigDecimal("101.25"),
                Instant.parse("2023-06-01T12:00:00Z")
            );

            SendResult<String, Object> correctSend = kafkaTemplate.send("prices", "GAMZ", getMapper().writeValueAsBytes(validTick)).get();

            try (Admin admin = Admin.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers()))) {

                await()
                    .atMost(Duration.ofSeconds(30))
                    .untilAsserted(() -> {
                        Map<TopicPartition, OffsetAndMetadata> topicPartitionOffsetAndMetadataMap = admin.listConsumerGroupOffsets("portfolio").partitionsToOffsetAndMetadata().get();

                        // We have to find the correct partition, there are 3 of them.
                        int partition = correctSend.getRecordMetadata().partition();
                        TopicPartition topicPartition = new TopicPartition("prices", partition);

                        // We make sure that the offset has moved forward as expected.
                        assertThat(topicPartitionOffsetAndMetadataMap).isNotEmpty();
                        assertThat(topicPartitionOffsetAndMetadataMap.get(topicPartition).offset())
                            .isEqualTo(correctSend.getRecordMetadata().offset() + 1);
                    });

                // Finally we check that there are no more records in the DLT topic, in case our correct message was sent there by mistake.
                var inRecords = consumer.poll(Duration.ofSeconds(1));
                assertThat(inRecords.count()).isEqualTo(0);
            }
        }
    }

// --- helpers ---

    private JsonMapper getMapper() {
        return JsonMapper.builder()
            .build();
    }

}
