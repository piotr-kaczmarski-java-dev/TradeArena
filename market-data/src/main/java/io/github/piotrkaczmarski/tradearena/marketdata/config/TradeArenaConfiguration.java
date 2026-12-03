package io.github.piotrkaczmarski.tradearena.marketdata.config;

import io.github.piotrkaczmarski.tradearena.marketdata.Instrument;
import io.github.piotrkaczmarski.tradearena.marketdata.InstrumentPrices;
import io.github.piotrkaczmarski.tradearena.marketdata.PriceSimulator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.util.Set;
import java.util.random.RandomGenerator;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(SimulatorProperties.class)
public class TradeArenaConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public RandomGenerator randomGenerator() {
        return RandomGenerator.getDefault();
    }

    @Bean
    public PriceSimulator priceSimulator() {
        return new PriceSimulator();
    }

    @Bean
    public InstrumentPrices instrumentPrices(
        SimulatorProperties simulatorProperties,
        Clock clock,
        RandomGenerator randomGenerator,
        PriceSimulator priceSimulator) {

        Set<Instrument> testInstruments = Set.of(
                new Instrument("BOKS", 150.0, 0.2, 0.01),
                new Instrument("CARS", 2800.0, 0.25, 0.015),
                new Instrument("COMP", 3400.0, 0.3, 0.02)
        );

        return new InstrumentPrices(
            testInstruments,
            clock,
            randomGenerator,
            simulatorProperties.tickInterval().multipliedBy(simulatorProperties.timeSpeed()),
            0.01,
            priceSimulator

        );
    }

}
