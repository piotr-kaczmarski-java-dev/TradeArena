package io.github.piotrkaczmarski.tradearena.marketdata;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import io.github.piotrkaczmarski.tradearena.events.PriceTick;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.piotrkaczmarski.tradearena.marketdata.Instrument.ShockProfile;

/**
 * Class responsible for storing and updating instrument prices.
 *
 * Not thread-safe, intended to be owned and called by a single component.
 */
public class InstrumentPrices {

    private static final double NANOS_PER_HOUR = 3_600_000_000_000.0;

    private static final Logger LOGGER = LoggerFactory.getLogger(InstrumentPrices.class);

    private final PriceSimulator priceSimulator;
    private final Clock clock;
    private final RandomGenerator randomGenerator;

    private final TreeMap<String, Double> prices;
    private final TreeMap<String, Instrument> instruments;
    private final Set<String> haltedInstruments = new HashSet<>();
    private final double dtHours;
    private final double haltThreshold;

    public InstrumentPrices(
            Set<Instrument> instruments,
            Clock clock,
            RandomGenerator randomGenerator,
            Duration dt,
            double haltThreshold,
            PriceSimulator priceSimulator) {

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
        if (!Double.isFinite(haltThreshold)) {
            throw new IllegalArgumentException("haltThreshold must be finite");
        }
        if (haltThreshold <= 0.0d) {
            throw new IllegalArgumentException("haltThreshold must positive");
        }
        instruments.forEach(i -> {
            if (i.startingPrice() <= haltThreshold)
                throw new IllegalArgumentException("instruments.*.startingPrice must be greater than haltThreshold");
        });

        dtHours = dt.toNanos() / NANOS_PER_HOUR;

        instruments.forEach(i -> {
            if (i.shockProfile().ratePerHour() * dtHours > 1d)
                throw new IllegalArgumentException(
                        "instruments.*.shockProfile.ratePerHour (" + i.shockProfile().ratePerHour() + ") * dt ("
                                + dtHours + ") must be less or equal to 1");
        });

        Objects.requireNonNull(priceSimulator, "priceSimulator must not be null");
        this.priceSimulator = priceSimulator;

        this.instruments = new TreeMap<>(
                instruments.stream()
                        .collect(Collectors.toMap(Instrument::symbol, i -> i)));

        this.clock = clock;
        this.randomGenerator = randomGenerator;
        this.prices = new TreeMap<>(
                instruments.stream()
                        .collect(
                                Collectors.toMap(Instrument::symbol, Instrument::startingPrice)));
        this.haltThreshold = haltThreshold;
    }

    public List<PriceTick> tick() {
        for (String ticker : prices.keySet()) {
            double currentPrice = prices.get(ticker);

            Instrument instrument = instruments.get(ticker);

            if (isHalted(ticker)) {
                // We leave the price as is
                continue;
            }

            double driftPerHour = instrument.driftPerHour();

            ShockProfile shockProfile = instrument.shockProfile();

            double shockHappensVal = randomGenerator.nextDouble();
            double ratePerHour = shockProfile.ratePerHour();

            double shockValue = 0d;
            // In the condition we use 1 - shockHappensVal because we want 0 to mean "no
            // shock"
            // so that all the tests that do not mock nextDouble, which will get 0 for that
            // call assume no shock.
            if (ratePerHour * dtHours > (1 - shockHappensVal)) {
                // Shock happened
                shockValue = randomGenerator
                        .nextDouble(shockProfile.minLogReturnMagnitude(), shockProfile.maxLogReturnMagnitude());
                if (!randomGenerator.nextBoolean()) {
                    shockValue *= -1d;
                }
            }

            double newPrice = priceSimulator.nextPrice(
                    currentPrice,
                    instrument.sigmaPerSqrtHour(),
                    dtHours,
                    randomGenerator.nextGaussian(),
                    driftPerHour,
                    shockValue);

            if (newPrice <= haltThreshold) {
                LOGGER.info("Halted {} at price {}", ticker, newPrice);
                haltedInstruments.add(ticker);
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

    public boolean isHalted(String symbol) {
        return haltedInstruments.contains(symbol);
    }
}
