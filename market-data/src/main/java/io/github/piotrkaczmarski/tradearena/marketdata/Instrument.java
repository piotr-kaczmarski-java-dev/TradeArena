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
        if (Double.isNaN(startingPrice) || Double.isInfinite(startingPrice)) {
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

    public static record ShockProfile(double chancePerHour, double minPercent, double maxPercent) {
        public ShockProfile {
            if (Double.isNaN(chancePerHour) || Double.isInfinite(chancePerHour) || chancePerHour < 0) {
                throw new IllegalArgumentException("chancePerHour must be a number between 0 and 1");
            }
            if (Double.isNaN(minPercent) || Double.isInfinite(minPercent)) {
                throw new IllegalArgumentException("minPercent must be a valid number");
            }
            if (Double.isNaN(maxPercent) || Double.isInfinite(maxPercent)) {
                throw new IllegalArgumentException("maxPercent must be a valid number");
            }
            if (minPercent > maxPercent) {
                throw new IllegalArgumentException("minPercent must be less than or equal to maxPercent");
            }
        }
    }
}
