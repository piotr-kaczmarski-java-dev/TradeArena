package io.github.piotrkaczmarski.tradearena.marketdata.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "tradearena.simulator")
public record SimulatorProperties(
        Duration tickInterval,
        long timeSpeed
) {
    public SimulatorProperties{
        if (tickInterval == null || tickInterval.isNegative() || tickInterval.isZero()) {
            throw new IllegalArgumentException("tickInterval must be positive");
        }
        if (timeSpeed <= 0) {
            throw new IllegalArgumentException("timeSpeed must be positive");
        }
    }
}
