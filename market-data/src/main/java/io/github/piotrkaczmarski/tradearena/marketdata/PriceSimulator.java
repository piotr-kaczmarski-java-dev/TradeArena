package io.github.piotrkaczmarski.tradearena.marketdata;

public class PriceSimulator {

    /**
     * Applies one log-normal step to {@code price}:
     * {@code price * exp((driftPerHour - sigmaPerSqrtHour^2 / 2) * dtHours + sigmaPerSqrtHour * sqrt(dtHours) * normalDraw)}.
     *
     * @param price            current price; must be finite and positive
     * @param sigmaPerSqrtHour volatility per square root of one hour; must be
     *                         finite and non-negative
     * @param dtHours          tick length in hours; must be finite and positive
     *                         (zero is rejected as a likely misconfiguration)
     * @param normalDraw       standard-normal random draw; must be finite
     * @param driftPerHour     drift per one hour; must be finite
     * @return the next price, always finite and positive
     * @throws IllegalArgumentException if any argument is out of range
     * @throws ArithmeticException      if the arguments are valid on their own but
     *                                  the step overflows to infinity or underflows
     *                                  to zero
     */
    public double nextPrice(
            double price,
            double sigmaPerSqrtHour,
            double dtHours,
            double normalDraw,
            double driftPerHour,
            double randomShock) {

        if (!Double.isFinite(price))
            throw new IllegalArgumentException("price must be a valid number");
        if (price <= 0)
            throw new IllegalArgumentException("price must be positive");

        if (!Double.isFinite(sigmaPerSqrtHour))
            throw new IllegalArgumentException("sigmaPerSqrtHour must be a valid number");
        if (sigmaPerSqrtHour < 0)
            throw new IllegalArgumentException("sigmaPerSqrtHour must be non-negative");

        if (!Double.isFinite(dtHours))
            throw new IllegalArgumentException("dtHours must be a valid number");
        if (dtHours <= 0)
            throw new IllegalArgumentException("dtHours must be positive");

        if (!Double.isFinite(normalDraw))
            throw new IllegalArgumentException("normalDraw must be a valid number");

        if (!Double.isFinite(driftPerHour))
            throw new IllegalArgumentException("driftPerHour must be a valid number");

        // Each step moves the price by a steady trend (drift) plus a random normalDraw.
        // Random draws on their own would make prices creep upward on average, because
        // a rise always gains more than an equally sized fall loses. The small
        // subtraction in `drift` cancels that, so drift alone decides whether prices
        // grow on average. With drift = 0, the average price stays flat, but a typical
        // single price slowly sinks, while a few big winners keep the average up.
        // That's a trade-off between the average and the median.
        double next = price * Math.exp(
                ((driftPerHour - (sigmaPerSqrtHour * sigmaPerSqrtHour) / 2d) * dtHours)
                        +
                        sigmaPerSqrtHour * Math.sqrt(dtHours) * normalDraw
                        + randomShock);

        if (!Double.isFinite(next) || next <= 0)
            throw new ArithmeticException(
                    "price step out of range: price=" + price + ", sigmaPerSqrtHour=" + sigmaPerSqrtHour + ", dtHours="
                            + dtHours + ", normalDraw=" + normalDraw + ", driftPerHour=" + driftPerHour + ", next="
                            + next);

        return next;
    }
}
