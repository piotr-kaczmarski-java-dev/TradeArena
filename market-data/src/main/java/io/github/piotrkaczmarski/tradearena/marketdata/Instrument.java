package io.github.piotrkaczmarski.tradearena.marketdata;

import java.util.Objects;

public record Instrument(
        String symbol,
        double startingPrice,
        double sigmaPerSqrtHour,
        double driftPerHour,
        ShockProfile shockProfile) {

    public static final ShockProfile NONE = new ShockProfile(0d, 0d, 0d);

    public Instrument {
        if (symbol == null || symbol.isBlank()) {
            throw new IllegalArgumentException("symbol must not be null or blank");
        }
        if (!Double.isFinite(startingPrice)) {
            throw new IllegalArgumentException("startingPrice must be a valid number");
        }
        if (startingPrice < 0.01d) {
            throw new IllegalArgumentException("startingPrice must be greater or equal to 0.01");
        }
        if (!Double.isFinite(sigmaPerSqrtHour) || sigmaPerSqrtHour < 0) {
            throw new IllegalArgumentException("sigmaPerSqrtHour must be finite and non-negative");
        }
        if (!Double.isFinite(driftPerHour)) {
            throw new IllegalArgumentException("driftPerHour must be finite");
        }
        Objects.requireNonNull(shockProfile, "shockProfile must not be null");
    }

    public Instrument(
            String symbol,
            double startingPrice,
            double sigmaPerSqrtHour,
            double driftPerHour) {
        this(symbol, startingPrice, sigmaPerSqrtHour, driftPerHour, NONE);
    }

    public static record ShockProfile(double ratePerHour, double minLogReturnMagnitude,
            double maxLogReturnMagnitude) {
        public ShockProfile {
            if (!Double.isFinite(ratePerHour) || ratePerHour < 0) {
                throw new IllegalArgumentException("ratePerHour must be non-negative");
            }
            if (!Double.isFinite(minLogReturnMagnitude)) {
                throw new IllegalArgumentException("minLogReturnMagnitude must be a valid number");
            }
            if (!Double.isFinite(maxLogReturnMagnitude)) {
                throw new IllegalArgumentException("maxLogReturnMagnitude must be a valid number");
            }
            if (minLogReturnMagnitude < 0d) {
                throw new IllegalArgumentException("minLogReturnMagnitude must be non-negative");
            }
            if (maxLogReturnMagnitude < 0d) {
                throw new IllegalArgumentException("maxLogReturnMagnitude must be non-negative");
            }
            if (minLogReturnMagnitude > maxLogReturnMagnitude) {
                throw new IllegalArgumentException(
                        "minLogReturnMagnitude must be less than or equal to maxLogReturnMagnitude");
            }
        }
    }
}
