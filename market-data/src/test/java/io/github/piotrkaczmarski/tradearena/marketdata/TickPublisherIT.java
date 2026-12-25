package io.github.piotrkaczmarski.tradearena.marketdata;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
public class TickPublisherIT {

    private static final Set<String> EXPECTED_TICKS = Set.of("BOKS", "COMP", "CARS");

    @Container
    @ServiceConnection
    static KafkaContainer kafkaContainer = new KafkaContainer("apache/kafka:4.1.0")
        .withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");

    @BeforeAll
    static void beforeAll() throws Exception {
        try (Admin admin = Admin.create(Map.of(
            AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers()))) {
            admin.createTopics(
                List.of(
                    new NewTopic("prices", 3, (short) 1)
                )).all().get(30, TimeUnit.SECONDS);
        }
    }

    @Test
    void testTickArrivesAndKeyAgrees() {
        String groupId = "tick-publisher-it-keys-agree";
        List<ConsumerRecord<String, PriceTick>> records = collectTicks(groupId);
        assertThat(records)
            .allSatisfy(r -> assertThat(r.value().instrument()).isEqualTo(r.key()));
    }

    @Test
    void testInstrumentsUseMultiplePartitions() {
        String groupId = "tick-publisher-it-partitions";

        List<ConsumerRecord<String, PriceTick>> records = collectTicks(groupId);

        Map<String, Set<Integer>> instrumentsToPartitions = records.stream()
            .collect(Collectors.groupingBy(
                r -> r.value().instrument(),
                Collectors.mapping(ConsumerRecord::partition, Collectors.toSet())
            ));

        assertThat(EXPECTED_TICKS)
            .allSatisfy(tick -> {
                assertThat(instrumentsToPartitions.get(tick)).as("partitions for instrument %s", tick).hasSize(1);
            });

        Set<Integer> usedPartitions = records.stream()
            .map(ConsumerRecord::partition)
            .collect(Collectors.toSet());

        assertThat(usedPartitions).as("used partitions %s", usedPartitions).hasSizeGreaterThan(1);
    }

    // helpers:
    private List<ConsumerRecord<String, PriceTick>> collectTicks(String groupId) {
        Map<String, Integer> countsPerTick = new HashMap<>();
        int minTicksPerTicker = 5;

        List<ConsumerRecord<String, PriceTick>> records = new ArrayList<>();

        try (KafkaConsumer<String, PriceTick> consumer = new KafkaConsumer<>(
            Map.of(
                "bootstrap.servers", kafkaContainer.getBootstrapServers(),
                "group.id", groupId,
                "key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer",
                "value.deserializer", "org.springframework.kafka.support.serializer.JacksonJsonDeserializer",
                "auto.offset.reset", "earliest",
                "spring.json.value.default.type", "io.github.piotrkaczmarski.tradearena.events.PriceTick",
                "spring.json.use.type.headers", "false"
            )
        )) {
            consumer.subscribe(List.of("prices"));

            await()
                .atMost(Duration.ofSeconds(30))
                .untilAsserted(
                    () ->
                    {
                        ConsumerRecords<String, PriceTick> poll = consumer.poll(Duration.ofSeconds(1));

                        poll.forEach((it) -> {
                            if (EXPECTED_TICKS.contains(it.value().instrument())) {
                                countsPerTick.compute(it.value().instrument(), (key, value) -> {
                                    if (value == null) {
                                        return 1;
                                    } else {
                                        return value + 1;
                                    }
                                });
                                records.add(it);
                            }
                        });

                        assertThat(records.size()).isGreaterThanOrEqualTo(minTicksPerTicker * EXPECTED_TICKS.size());
                        assertThat(EXPECTED_TICKS).allSatisfy(
                            (k) -> {
                                assertThat(countsPerTick.get(k)).isGreaterThanOrEqualTo(minTicksPerTicker);
                            });
                    }
                );
        }

        return records;
    }
}
