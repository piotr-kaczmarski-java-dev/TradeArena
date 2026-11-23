package io.github.piotrkaczmarski.tradearena.marketdata;

import javax.swing.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLOutput;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/**
 * Class responsible for storing and updating instrument prices.
 *
 * Not thread-safe, intended to be owned and called by a single component.
 */
public class InstrumentPrices {

    private static final PriceSimulator STEP = new PriceSimulator();
    private final Clock clock;
    private final RandomGenerator randomGenerator;

    private final TreeMap<String, Double> prices;
    private final TreeMap<String, Instrument> instruments;
    private final Duration dt;
    private final double haltThreshold;

    public InstrumentPrices(
            Set<Instrument> instruments,
            Clock clock,
            RandomGenerator randomGenerator,
            Duration dt,
            double haltThreshold) {

        Objects.requireNonNull(instruments, "instruments must not be null");
        if (instruments.isEmpty()) {
            throw new IllegalArgumentException("instruments must not be empty");
        }
        Objects.requireNonNull(clock, "clock must not be null");
        Objects.requireNonNull(randomGenerator, "randomGenerator must not be null");
        Objects.requireNonNull(dt, "dt must not be null");
        if (!dt.isPositive()) {
            throw new IllegalArgumentException("dt must be positive");
        }
        instruments.forEach(i -> {
            Objects.requireNonNull(i, "instrument must not be null");
        });
        if (instruments.stream().map(Instrument::symbol).distinct().count() != instruments.size()) {
            throw new IllegalArgumentException("instruments must not contain duplicates");
        }
        if (haltThreshold <= 0.0d) {
            throw new IllegalArgumentException("haltThreshold must positive");
        }

        this.instruments = new TreeMap<>(
                instruments.stream()
                        .collect(Collectors.toMap(Instrument::symbol, i -> i)));

        this.clock = clock;
        this.randomGenerator = randomGenerator;
        this.prices = new TreeMap<>(
                instruments.stream()
                        .collect(
                                Collectors.toMap(Instrument::symbol, Instrument::startingPrice)));
        this.dt = dt;
        this.haltThreshold = haltThreshold;
    }

    public List<PriceTick> tick() {
        for (String ticker : prices.keySet()) {
            double currentPrice = prices.get(ticker);

            Instrument instrument = instruments.get(ticker);

            if (instrument.halted()) {
                // We leave the price as is
                continue;
            }

            double newPrice = STEP.nextPrice(
                    currentPrice,
                    instrument.sigmaPerSqrtHour(),
                    dt,
                    randomGenerator.nextGaussian(),
                    instrument.driftPerHour());

            if (newPrice <= haltThreshold) {
                System.out.println("Halting instrument: " + ticker + " due to price: " + newPrice);
                instrument = new Instrument(
                        instrument.symbol(),
                        instrument.startingPrice(),
                        instrument.sigmaPerSqrtHour(),
                        instrument.driftPerHour(),
                        true);
                instruments.put(ticker, instrument);
            } else {
                prices.put(ticker, newPrice);
            }
        }

        Instant timestamp = clock.instant();

        return prices.entrySet().stream()
                .map(
                        entry -> new PriceTick(
                                entry.getKey(),
                                BigDecimal.valueOf(entry.getValue()).setScale(2, RoundingMode.HALF_UP),
                                timestamp,
                                PriceTick.CURRENT_SCHEMA_VERSION))
                .collect(Collectors.toList());
    }

    public Instrument getInstrument(String symbol) {
        Objects.requireNonNull(symbol, "symbol must not be null");
        Instrument instrument = instruments.get(symbol);
        if (instrument == null) {
            throw new IllegalArgumentException("unknown symbol: " + symbol);
        }
        return instrument;
    }
}
